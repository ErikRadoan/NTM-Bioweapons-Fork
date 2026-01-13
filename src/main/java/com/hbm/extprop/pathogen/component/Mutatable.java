package com.hbm.extprop.pathogen.component;

/**
 * Interface for components that can be mutated by radiation.
 */
public interface Mutatable {

	/**
	 * Mutates this component based on the given context.
	 * @param ctx Mutation context containing radiation strength, RNG, etc.
	 */
	void mutate(MutationContext ctx);
}

