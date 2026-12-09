import java.util.Random;

/** Pack economy and card rolling. Uses plain arrays only (rule 4: no Java Collections). */
public class GameService {
    public static final int PACK_SIZE = 10;
    public static final int START_COINS = 10000;
    public static final int REWARD_PER_PACK = 25;
    public static final int QUESTION_REWARD_FIRST = 100;
    public static final int QUESTION_REWARD_REPEAT = 10;
    public static final int COINS_PER_MINUTE = 10;
    /** Offline earning stops accruing after this many minutes. */
    public static final int MAX_PASSIVE_MINUTES = 720;

    /**
     * Drop-rate weights (basis points of 10000):
     * Common 40%, Uncommon 27%, Rare 19%, Epic 10%, Legendary 3%, Mythic 1%
     */
    private static final int W_COMMON = 4000, W_UNCOMMON = 2700, W_RARE = 1900, W_EPIC = 1000, W_LEGEND = 300, W_MYTHIC = 100;
    private static final Random RNG = new Random();

    /** Coins received for selling one duplicate card. */
    public static int sellValue(String rarity) {
        switch (rarity) {
            case "mythic":   return 250;
            case "legend":   return 120;
            case "epic":     return 45;
            case "rare":     return 20;
            case "uncommon": return 14;
            default:         return 10;
        }
    }

    /** Rolls one card. Premium packs double the epic, legendary and mythic weights. */
    public static Universities.Uni roll(boolean premium) {
        int wc = W_COMMON, wu = W_UNCOMMON, wr = W_RARE;
        int we = premium ? W_EPIC * 2 : W_EPIC;
        int wl = premium ? W_LEGEND * 2 : W_LEGEND;
        int wm = premium ? W_MYTHIC * 2 : W_MYTHIC;
        int total = wc + wu + wr + we + wl + wm;
        int r = RNG.nextInt(total);
        String rarity;
        if (r < wc) rarity = "common";
        else if (r < wc + wu) rarity = "uncommon";
        else if (r < wc + wu + wr) rarity = "rare";
        else if (r < wc + wu + wr + we) rarity = "epic";
        else if (r < wc + wu + wr + we + wl) rarity = "legend";
        else rarity = "mythic";

        // pool of that rarity, filled into a plain array with a counter
        Universities.Uni[] pool = new Universities.Uni[Universities.size()];
        int n = Universities.byRarity(rarity, pool);
        if (n == 0) {
            // safety: fall back to any university if a rarity pool is somehow empty
            n = Universities.count;
            pool = Universities.ALL;
        }
        return pool[RNG.nextInt(n)];
    }

    /** Opens a pack: fills ids[0..PACK_SIZE-1] with rolled card ids. */
    public static String[] openPack(boolean premium) {
        String[] ids = new String[PACK_SIZE];
        for (int i = 0; i < PACK_SIZE; i++) {
            ids[i] = roll(premium).id;
        }
        return ids;
    }

    /** Looks up a pack by id using the inheritance hierarchy. Throws a custom exception if unknown. */
    public static Pack packById(String packId) throws InvalidPackException {
        if ("basic".equals(packId)) return new BasicPack();
        if ("premium".equals(packId)) return new PremiumPack();
        throw new InvalidPackException(packId == null ? "null" : packId);
    }
}
