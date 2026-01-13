package com.hbm.extprop.pathogen.component;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.NBTTagCompound;

import java.util.Random;

/**
 * Component for DNA sequence storage and mutation.
 * Used primarily by viruses and bacteria.
 */
public class DNAComponent implements PathogenComponent, Mutatable {

	private String dnaSequence;

	public DNAComponent(String dnaSequence) {
		this.dnaSequence = dnaSequence;
	}

	public String getDnaSequence() {
		return dnaSequence;
	}

	@Override
	public void mutate(MutationContext ctx) {
		if(dnaSequence == null || dnaSequence.isEmpty()) {
			return;
		}

		// More radiation strength = more DNA mutations (logarithmic)
		float strengthFactor = ctx.getStrengthFactor();
		int mutationCount = Math.max(1, (int)(strengthFactor * 5)); // 1 to 5 mutations

		StringBuilder mutatedDNA = new StringBuilder(dnaSequence);
		char[] bases = {'A', 'T', 'G', 'C'};

		for(int i = 0; i < mutationCount; i++) {
			int pos = ctx.random.nextInt(dnaSequence.length());
			mutatedDNA.setCharAt(pos, bases[ctx.random.nextInt(bases.length)]);
		}

		this.dnaSequence = mutatedDNA.toString();
	}

	@Override
	public String getKey() {
		return "dna";
	}

	@Override
	public Class<? extends PathogenComponent> getType() {
		return DNAComponent.class;
	}

	@Override
	public void save(NBTTagCompound nbt) {
		nbt.setString("dnaSequence", this.dnaSequence);
	}

	@Override
	public void serialize(ByteBuf buf) {
		byte[] dnaBytes = this.dnaSequence.getBytes();
		buf.writeInt(dnaBytes.length);
		buf.writeBytes(dnaBytes);
	}

	@Override
	public PathogenComponent copy() {
		return new DNAComponent(this.dnaSequence);
	}

	public static DNAComponent load(NBTTagCompound nbt) {
		return new DNAComponent(nbt.getString("dnaSequence"));
	}

	public static DNAComponent deserialize(ByteBuf buf) {
		int length = buf.readInt();
		byte[] dnaBytes = new byte[length];
		buf.readBytes(dnaBytes);
		return new DNAComponent(new String(dnaBytes));
	}
}

