package explicit;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import prism.PrismException;

public interface CSGStackelberg {
	/**
	 * returns name of the Solver
	**/
	public String getSolverName();

	/**
	 * Updates the matrices with the new bimatrix game
	 * @param nrows number of rows
	 * @param ncols number of columns
	 * @param a leader matrix
	 * @param b follower matrix
	**/
	public void update(int nrows, int ncols, double[][] a, double[][] b);


	/**
	 * returns the computed Stackelberg Equilibria
	 */
    public StackelbergResult getResult();

	/**
	 * computes the Stackelberg Equilibria
	**/
	public void computeEquilibria() throws PrismException;
}
