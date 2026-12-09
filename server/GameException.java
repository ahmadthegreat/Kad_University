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

/** Thrown when the hourly Premium pack limit (5/hour) is exhausted. */
class PremiumLimitException extends GameException {
    public PremiumLimitException(long millisRemaining) {
        super(String.format(
            "Premium pack limit reached (5 per hour). Try again in %d min %02d sec.",
            millisRemaining / 60000, (millisRemaining % 60000) / 1000));
    }
}

/** Thrown when a chat question has nothing to do with the university. */
class OffTopicQuestionException extends GameException {
    public OffTopicQuestionException(String uniName) {
        super("That question is a bit off-topic! Please ask something about " + uniName + " — its courses, location, student life, history, or anything university-related.");
    }
}

/** Thrown when the AI service cannot be reached (bad key, quota, network). */
class AIUnavailableException extends GameException {
    public AIUnavailableException() {
        super("The AI assistant is unavailable right now (no valid API key or quota exceeded). Set a working key in gemini-api-key.txt and restart the server.");
    }
}

/** Thrown when every API key in the pool is rate-limited or the service is down. */
class NoKeysAvailableException extends GameException {
    public NoKeysAvailableException(String message) {
        super(message);
    }
}
