package org.example.service;

import org.example.entity.ApprovalHistory;
import org.example.entity.ClaimApproval;
import org.example.repository.ApprovalHistoryRepository;
import org.example.repository.ClaimApprovalRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("test")
class ClaimApprovalIntegrationTest {
    private static final AtomicLong CLAIM_IDS = new AtomicLong(System.currentTimeMillis());

    @DynamicPropertySource
    static void requireTestDatabaseCredentials(DynamicPropertyRegistry properties) {
        String username = requiredEnvironmentVariable("APPROVAL_TEST_DB_USERNAME");
        String password = requiredEnvironmentVariable("APPROVAL_TEST_DB_PASSWORD");
        properties.add("spring.datasource.username", () -> username);
        properties.add("spring.datasource.password", () -> password);
    }

    @Autowired ClaimApprovalService service;
    @Autowired ClaimApprovalRepository approvals;
    @Autowired ApprovalHistoryRepository history;

    @MockitoSpyBean ApprovalHistoryRepository historySpy;

    @Test
    void persistsApprovalAndExactlyOneHistoryEntry() {
        long claimId = nextClaimId();

        ClaimApprovalService.DecisionResult result = service.recordDecision(
                claimId, 101L, ClaimApproval.Decision.APPROVED, "Approved for reimbursement");

        assertTrue(result.created());
        ClaimApproval persisted = approvals.findByClaimId(claimId).orElseThrow();
        assertEquals(101L, persisted.getManagerId());
        assertEquals(ClaimApproval.Decision.APPROVED, persisted.getDecision());
        assertEquals("Approved for reimbursement", persisted.getComments());
        List<ApprovalHistory> entries = history.findByClaimIdOrderByActionAtAsc(claimId);
        assertEquals(1, entries.size());
        assertHistoryMatches(entries.getFirst(), persisted);
    }

    @Test
    void persistsRejectionAndHistory() {
        long claimId = nextClaimId();

        service.recordDecision(claimId, 102L, ClaimApproval.Decision.REJECTED, "Receipt is missing");

        ClaimApproval persisted = approvals.findByClaimId(claimId).orElseThrow();
        assertEquals(102L, persisted.getManagerId());
        assertEquals(ClaimApproval.Decision.REJECTED, persisted.getDecision());
        assertEquals("Receipt is missing", persisted.getComments());
        List<ApprovalHistory> entries = history.findByClaimIdOrderByActionAtAsc(claimId);
        assertEquals(1, entries.size());
        assertHistoryMatches(entries.getFirst(), persisted);
    }

    @Test
    void duplicateDecisionConflictsAndLeavesOriginalApprovalAndHistoryUnchanged() {
        long claimId = nextClaimId();
        service.recordDecision(claimId, 103L, ClaimApproval.Decision.APPROVED, "Original decision");

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.recordDecision(claimId, 104L, ClaimApproval.Decision.REJECTED, "Changed decision"));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        ClaimApproval persisted = approvals.findByClaimId(claimId).orElseThrow();
        assertEquals(103L, persisted.getManagerId());
        assertEquals(ClaimApproval.Decision.APPROVED, persisted.getDecision());
        assertEquals("Original decision", persisted.getComments());
        List<ApprovalHistory> entries = history.findByClaimIdOrderByActionAtAsc(claimId);
        assertEquals(1, entries.size());
        assertEquals(103L, entries.getFirst().getManagerId());
        assertEquals(ClaimApproval.Decision.APPROVED, entries.getFirst().getDecision());
    }

    @Test
    void historyWriteFailureRollsBackApprovalInMySql() {
        long claimId = nextClaimId();
        doThrow(new DataIntegrityViolationException("Simulated history persistence failure"))
                .when(historySpy).save(any(ApprovalHistory.class));

        assertThrows(DataIntegrityViolationException.class,
                () -> service.recordDecision(claimId, 105L, ClaimApproval.Decision.APPROVED, "Will roll back"));

        assertTrue(approvals.findByClaimId(claimId).isEmpty(),
                "Approval insert must be rolled back when history persistence fails");
        assertTrue(history.findByClaimIdOrderByActionAtAsc(claimId).isEmpty());
    }

    @Test
    void simultaneousFirstDecisionsPersistOneApprovalAndOneHistoryAndReturnConflictToLoser() throws Exception {
        long claimId = nextClaimId();
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Attempt> first = executor.submit(() -> submitAfterBarrier(
                    ready, start, claimId, 106L, ClaimApproval.Decision.APPROVED, "First"));
            Future<Attempt> second = executor.submit(() -> submitAfterBarrier(
                    ready, start, claimId, 107L, ClaimApproval.Decision.REJECTED, "Second"));

            assertTrue(ready.await(10, TimeUnit.SECONDS), "Both requests should reach the start barrier");
            start.countDown();
            Attempt firstAttempt = first.get(30, TimeUnit.SECONDS);
            Attempt secondAttempt = second.get(30, TimeUnit.SECONDS);
            List<Attempt> attempts = List.of(firstAttempt, secondAttempt);

            assertEquals(1, attempts.stream().filter(Attempt::succeeded).count());
            assertEquals(1, attempts.stream().filter(a -> a.status() == HttpStatus.CONFLICT).count());

            ClaimApproval persisted = approvals.findByClaimId(claimId).orElseThrow();
            assertTrue(persisted.getManagerId() == 106L || persisted.getManagerId() == 107L);
            List<ApprovalHistory> entries = history.findByClaimIdOrderByActionAtAsc(claimId);
            assertEquals(1, entries.size());
            assertHistoryMatches(entries.getFirst(), persisted);
        } finally {
            start.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS));
        }
    }

    @Test
    void retrievesPersistedApprovalAndHistory() {
        long claimId = nextClaimId();
        service.recordDecision(claimId, 108L, ClaimApproval.Decision.APPROVED, "Retrieve this");

        ClaimApproval current = service.getCurrentApproval(claimId);
        List<ApprovalHistory> entries = service.getApprovalHistory(claimId);

        assertEquals(claimId, current.getClaimId());
        assertEquals(108L, current.getManagerId());
        assertEquals(ClaimApproval.Decision.APPROVED, current.getDecision());
        assertEquals(1, entries.size());
        assertHistoryMatches(entries.getFirst(), current);
    }

    private Attempt submitAfterBarrier(CountDownLatch ready, CountDownLatch start,
                                       long claimId, long managerId,
                                       ClaimApproval.Decision decision, String comments) throws InterruptedException {
        ready.countDown();
        if (!start.await(10, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Timed out waiting for concurrent submission start");
        }
        try {
            service.recordDecision(claimId, managerId, decision, comments);
            return new Attempt(true, HttpStatus.CREATED);
        } catch (ResponseStatusException ex) {
            return new Attempt(false, HttpStatus.valueOf(ex.getStatusCode().value()));
        }
    }

    private static long nextClaimId() {
        return CLAIM_IDS.incrementAndGet();
    }

    private static String requiredEnvironmentVariable(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Set " + name
                    + " to run MySQL integration tests against the dedicated approval_test_db database");
        }
        return value;
    }

    private static void assertHistoryMatches(ApprovalHistory entry, ClaimApproval approval) {
        assertEquals(approval.getClaimId(), entry.getClaimId());
        assertEquals(approval.getManagerId(), entry.getManagerId());
        assertEquals(approval.getDecision(), entry.getDecision());
        assertEquals(approval.getComments(), entry.getComments());
    }

    private record Attempt(boolean succeeded, HttpStatus status) { }
}
