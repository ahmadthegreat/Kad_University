/**
 * Custom exception hierarchy for KadUniversiti (rule 4: custom exceptions).
 * GameException is the abstract parent; specific invalid situations are subclasses
 * that carry a user-facing message.
 */
public abstract class GameException extends Exception {
    public GameException(String message) {
        super(message);
    }
}

/** Thrown when a player tries to open a pack without enough coins. */
class InsufficientCoinsException extends GameException {
    public InsufficientCoinsException(int cost, int coins) {
        super("Not enough coins: a pack costs " + cost + " but you have " + coins + ".");
    }
}

/** Thrown for an unknown or invalid pack id. */
class InvalidPackException extends GameException {
    public InvalidPackException(String packId) {
        super("Unknown pack id: " + packId);
    }
}

/** Thrown when a player tries to sell their only copy of a card. */
class CannotSellLastCardException extends GameException {
    public CannotSellLastCardException(String uniName) {
        super("You need at least 2 copies to sell " + uniName + ".");
    }
}

/** Thrown when a question is empty or too long. */
class InvalidQuestionException extends GameException {
    public InvalidQuestionException(String reason) {
        super("Invalid question: " + reason);
    }
}

/** Thrown for unknown university ids in chat/sell requests. */
class UnknownUniversityException extends GameException {
    public UnknownUniversityException(String uniId) {
        super("Unknown university id: " + uniId);
    }
}

/** Thrown when a player id is missing or malformed. */
class InvalidPlayerException extends GameException {
    public InvalidPlayerException(String reason) {
        super("Invalid player id: " + reason);
    }
}
