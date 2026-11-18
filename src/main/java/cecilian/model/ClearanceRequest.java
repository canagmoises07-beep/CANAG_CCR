package cecilian.model;

public record ClearanceRequest(
        int requestId,
        int studentId,
        String semester,
        String status,
        String submittedAt
) {}