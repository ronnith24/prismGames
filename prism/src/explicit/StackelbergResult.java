package explicit;

import java.util.List;

public class StackelbergResult {

    public final List<double[]> leaderStrategies;   // one per equilibrium
    public final List<Integer> followerActions;
    public final List<Double> leaderPayoffs;
    public final List<Double> followerPayoffs;

    public StackelbergResult(List<double[]> leaderStrategies,
                             List<Integer> followerActions,
                             List<Double> leaderPayoffs,
                             List<Double> followerPayoffs) {

        this.leaderStrategies = leaderStrategies;
        this.followerActions = followerActions;
        this.leaderPayoffs = leaderPayoffs;
        this.followerPayoffs = followerPayoffs;
    }

    public int size() {
        return leaderStrategies.size();
    }
}