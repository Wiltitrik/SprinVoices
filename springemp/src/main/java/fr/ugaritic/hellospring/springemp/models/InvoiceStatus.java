package fr.ugaritic.hellospring.springemp.models;

public enum InvoiceStatus {
    CREATED,
    INVOICED,
    PAID;

    public String getLabel() {
        return switch (this) {
            case CREATED -> "Brouillon";
            case INVOICED -> "Émise";
            case PAID -> "Payée";
        };
    }
}

