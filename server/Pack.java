/**
 * Inheritance hierarchy for packs (rule 4: inheritance and polymorphism).
 * Pack is the abstract parent; each subclass overrides cost(), premium() and label().
 * rollPack() is polymorphic shared logic that uses the overridden methods.
 */
public abstract class Pack {
    private final String id;

    protected Pack(String id) {
        this.id = id;
    }

    public String getId() { return id; }

    /** Cost in coins — differs per pack type. */
    public abstract int cost();

    /** Whether this pack boosts rare rarities. */
    public abstract boolean premium();

    /** Display label used in messages. */
    public abstract String label();

    /** Opens the pack polymorphically: 10 cards rolled with this pack's odds. */
    public String[] rollPack() {
        return GameService.openPack(premium());
    }

    /** Shared validation: can this player afford the pack? Throws a custom exception if not. */
    public void checkAffordable(int coins) throws InsufficientCoinsException {
        if (coins < cost()) {
            throw new InsufficientCoinsException(cost(), coins);
        }
    }
}

class BasicPack extends Pack {
    public BasicPack() { super("basic"); }
    @Override public int cost() { return 100; }
    @Override public boolean premium() { return false; }
    @Override public String label() { return "Basic Pack"; }
}

class PremiumPack extends Pack {
    public PremiumPack() { super("premium"); }
    @Override public int cost() { return 250; }
    @Override public boolean premium() { return true; }
    @Override public String label() { return "Premium Pack"; }
}
