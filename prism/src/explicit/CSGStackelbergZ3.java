package explicit;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import prism.PrismException;

import com.microsoft.z3.Context;
import com.microsoft.z3.Optimize;
import com.microsoft.z3.RealExpr;
import com.microsoft.z3.ArithExpr;
import com.microsoft.z3.Model;
import com.microsoft.z3.Status;
import com.microsoft.z3.Expr;
import com.microsoft.z3.RatNum;
import com.microsoft.z3.AlgebraicNum;


public class CSGStackelbergZ3 implements CSGStackelberg {

    private int nrows;
    private int ncols;
    private double[][] a;
    private double[][] b;

    private StackelbergResult result;

    @Override
    public String getSolverName() {
        return "Z3 Column-by-Column Strong Stackelberg Solver";
    }

    @Override
    public void update(int nrows, int ncols, double[][] a, double[][] b) {
        this.nrows = nrows;
        this.ncols = ncols;
        this.a = a;
        this.b = b;
    }

    @Override
    public StackelbergResult getResult() {
        return result;
    }

    /**
     * Convert Z3 numeric value to double (handles rational & algebraic)
     */
    public double getDoubleValue(Model model, Expr expr) {

        Expr interp = model.evaluate(expr, false);

        if (interp instanceof RatNum) {
            RatNum v = (RatNum) interp;
            return v.getBigIntNumerator().doubleValue() /
                   v.getBigIntDenominator().doubleValue();
        }
        else if (interp instanceof AlgebraicNum) {
            AlgebraicNum v = (AlgebraicNum) interp;
            RatNum approx = v.toUpper(12); // precision 12 digits
            return approx.getBigIntNumerator().doubleValue() /
                   approx.getBigIntDenominator().doubleValue();
        }
        else {
            return Double.NaN;
        }
    }

    @Override
    public void computeEquilibria() throws PrismException {

        double bestLeaderValue = Double.NEGATIVE_INFINITY;

        List<double[]> leaderStrategies = new ArrayList<>();
        List<Integer> followerActions = new ArrayList<>();
        List<Double> leaderPayoffs = new ArrayList<>();
        List<Double> followerPayoffs = new ArrayList<>();

        double tolerance = 1e-8;

        for (int j = 0; j < ncols; j++) {

            try (Context ctx = new Context(new HashMap<>())) {

                Optimize opt = ctx.mkOptimize();

                // --- Leader probabilities ---
                RealExpr[] p = new RealExpr[nrows];

                for (int i = 0; i < nrows; i++) {
                    p[i] = ctx.mkRealConst("p_" + i);
                    opt.Add(ctx.mkGe(p[i], ctx.mkReal(0)));
                }

                // Sum p_i = 1
                ArithExpr sum = ctx.mkReal(0);
                for (int i = 0; i < nrows; i++)
                    sum = ctx.mkAdd(sum, p[i]);

                opt.Add(ctx.mkEq(sum, ctx.mkReal(1)));

                // --- Follower best response constraints ---
                ArithExpr payoffJ = ctx.mkReal(0);
                for (int i = 0; i < nrows; i++)
                    payoffJ = ctx.mkAdd(payoffJ,
                            ctx.mkMul(p[i],
                                    ctx.mkReal(Double.toString(b[i][j]))));

                for (int k = 0; k < ncols; k++) {

                    if (k == j) continue;

                    ArithExpr payoffK = ctx.mkReal(0);
                    for (int i = 0; i < nrows; i++)
                        payoffK = ctx.mkAdd(payoffK,
                                ctx.mkMul(p[i],
                                        ctx.mkReal(Double.toString(b[i][k]))));

                    opt.Add(ctx.mkGe(payoffJ, payoffK));
                }

                // --- Leader objective ---
                ArithExpr leaderObjective = ctx.mkReal(0);
                for (int i = 0; i < nrows; i++)
                    leaderObjective = ctx.mkAdd(leaderObjective,
                            ctx.mkMul(p[i],
                                    ctx.mkReal(Double.toString(a[i][j]))));

                opt.MkMaximize(leaderObjective);

                if (opt.Check() != Status.SATISFIABLE)
                    continue;

                Model model = opt.getModel();

                double leaderValue = getDoubleValue(model, leaderObjective);

                double[] leaderStrategy = new double[nrows];
                for (int i = 0; i < nrows; i++)
                    leaderStrategy[i] = getDoubleValue(model, p[i]);

                double followerValue = getDoubleValue(model, payoffJ);

                if (leaderValue > bestLeaderValue + tolerance) {

                    bestLeaderValue = leaderValue;

                    leaderStrategies.clear();
                    followerActions.clear();
                    leaderPayoffs.clear();
                    followerPayoffs.clear();
                }

                if (Math.abs(leaderValue - bestLeaderValue) <= tolerance) {

                    leaderStrategies.add(leaderStrategy);
                    followerActions.add(j);
                    leaderPayoffs.add(leaderValue);
                    followerPayoffs.add(followerValue);
                }
            }
        }

        if (leaderStrategies.isEmpty())
            throw new PrismException("No Stackelberg equilibrium found.");

        this.result = new StackelbergResult(
                leaderStrategies,
                followerActions,
                leaderPayoffs,
                followerPayoffs
        );
    }
}