package com.aresa.med.scan;

import com.aresa.med.domain.ScanVerdict;

public record ScanOutcome(ScanVerdict verdict, String detail) {
    public static ScanOutcome clean() { return new ScanOutcome(ScanVerdict.CLEAN, null); }
    public static ScanOutcome infected(String d) { return new ScanOutcome(ScanVerdict.INFECTED, d); }
    public static ScanOutcome error(String d) { return new ScanOutcome(ScanVerdict.ERROR, d); }
}
