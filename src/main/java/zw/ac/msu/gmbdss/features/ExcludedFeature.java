package zw.ac.msu.gmbdss.features;

/**
 * A dataset column that must not be supplied to a model, together with the reason.
 */
public record ExcludedFeature(String column, String reason) {
}
