
package org.example.controller;

import lombok.RequiredArgsConstructor;
import org.example.entity.Reimbursement;
import org.example.service.ReimbursementService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reimbursements")
@RequiredArgsConstructor
public class ReimbursementController {

    private final ReimbursementService reimbursementService;

    @PostMapping
    public Reimbursement createReimbursement(
            @RequestBody Reimbursement reimbursement) {
        return reimbursementService.createReimbursement(reimbursement);
    }

    @GetMapping
    public List<Reimbursement> getAllReimbursements() {
        return reimbursementService.getAllReimbursements();
    }

    @GetMapping("/{id}")
    public Reimbursement getReimbursementById(@PathVariable Long id) {
        return reimbursementService.getReimbursementById(id);
    }
}
