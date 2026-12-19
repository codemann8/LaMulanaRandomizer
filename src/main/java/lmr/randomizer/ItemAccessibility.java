package lmr.randomizer;

/**
 * How strictly item placement has to leave the seed reachable.
 */
public enum ItemAccessibility {
    GUARANTEED("logic.itemAccessibility.guaranteed"),
    LEGACY("logic.itemAccessibility.legacy"),
    NO_GUARANTEE("logic.itemAccessibility.none");

    private final String textKey;

    ItemAccessibility(String textKey) {
        this.textKey = textKey;
    }

    public String getTextKey() {
        return textKey;
    }
}
