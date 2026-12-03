package cecilian.model;

public record ClearanceRequest(
        int clearanceId,
        int studentId,
        String requestDate,
        String overallStatus,
        String completionDate
) {}