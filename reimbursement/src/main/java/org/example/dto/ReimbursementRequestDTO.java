package org.example.dto;

public class ReimbursementRequestDTO {
        private Long claimId;
        private Long employeeId;

        public Long getClaimId() {
            return claimId;
        }

        public void setClaimId(Long claimId) {
            this.claimId = claimId;
        }

        public Long getEmployeeId() {
            return employeeId;
        }

        public void setEmployeeId(Long employeeId) {
            this.employeeId = employeeId;
        }
    }
