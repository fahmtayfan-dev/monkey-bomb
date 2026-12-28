package com.zeyad.monkeybomb;

/**
 * The end-of-stage vote on the saboteur. The team wins the bonus only when the
 * saboteur gets a clear majority of the votes that were actually cast.
 */
public final class Vote {

    private final int players;
    private final int[] votes;
    private int cast;

    public Vote(int players) {
        this.players = Math.max(1, players);
        this.votes = new int[this.players];
        for (int i = 0; i < this.votes.length; i++) {
            this.votes[i] = -1;
        }
    }

    public void cast(int voter, int suspect) {
        if (voter < 0 || voter >= players || suspect < 0 || suspect >= players || voter == suspect) {
            return;
        }
        if (votes[voter] < 0) {
            cast++;
        }
        votes[voter] = suspect;
    }

    public int castCount() {
        return cast;
    }

    public int[] tally() {
        int[] count = new int[players];
        for (int suspect : votes) {
            if (suspect >= 0) {
                count[suspect]++;
            }
        }
        return count;
    }

    /** The player with the most votes, or -1 when there is no single leader. */
    public int leader() {
        int[] count = tally();
        int best = -1;
        int bestCount = 0;
        boolean tie = false;
        for (int i = 0; i < count.length; i++) {
            if (count[i] > bestCount) {
                best = i;
                bestCount = count[i];
                tie = false;
            } else if (count[i] == bestCount && bestCount > 0) {
                tie = true;
            }
        }
        if (bestCount == 0 || tie) {
            return -1;
        }
        return best;
    }

    /** True when the team exposed the saboteur. */
    public boolean caught(int saboteur) {
        if (saboteur < 0 || cast == 0) {
            return false;
        }
        int[] count = tally();
        int saboteurVotes = saboteur < count.length ? count[saboteur] : 0;
        return leader() == saboteur && saboteurVotes * 2 > cast;
    }
}
