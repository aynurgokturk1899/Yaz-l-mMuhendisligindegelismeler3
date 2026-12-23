package facade;

public final class PlanChanged {
    final Long patientId;
    final String kind;

    PlanChanged(Long patientId, String kind) {
        this.patientId = patientId;
        this.kind = kind;
    }
}
