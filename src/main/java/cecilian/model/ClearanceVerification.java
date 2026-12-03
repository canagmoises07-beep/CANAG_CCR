package cecilian.model;

public record ClearanceVerification(
        int verificationId,
        int clearanceId,
        int departmentId,
        String departmentName,
        Integer staffId,
        String verificationStatus,
        String remarks,
        String verificationDate
) {}