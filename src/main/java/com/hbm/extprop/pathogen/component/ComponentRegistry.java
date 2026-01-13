package com.hbm.extprop.pathogen.component;

import com.hbm.extprop.pathogen.component.symptom.*;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.NBTTagCompound;

import java.util.HashMap;
import java.util.Map;

/**
 * Registry for pathogen component factories.
 * Allows dynamic loading of components from NBT/network data.
 */
public class ComponentRegistry {

	public interface Factory {
		PathogenComponent createFromNBT(NBTTagCompound nbt);
		PathogenComponent createFromByteBuf(ByteBuf buf);
	}

	private static final Map<String, Factory> factories = new HashMap<>();

	static {
		// Register built-in component types
		register("dna", new Factory() {
			@Override
			public PathogenComponent createFromNBT(NBTTagCompound nbt) {
				return DNAComponent.load(nbt);
			}
			@Override
			public PathogenComponent createFromByteBuf(ByteBuf buf) {
				return DNAComponent.deserialize(buf);
			}
		});

		register("transmissibility", new Factory() {
			@Override
			public PathogenComponent createFromNBT(NBTTagCompound nbt) {
				return TransmissibilityComponent.load(nbt);
			}
			@Override
			public PathogenComponent createFromByteBuf(ByteBuf buf) {
				return TransmissibilityComponent.deserialize(buf);
			}
		});

		register("airborne", new Factory() {
			@Override
			public PathogenComponent createFromNBT(NBTTagCompound nbt) {
				return AirborneComponent.load(nbt);
			}
			@Override
			public PathogenComponent createFromByteBuf(ByteBuf buf) {
				return AirborneComponent.deserialize(buf);
			}
		});

		register("durability", new Factory() {
			@Override
			public PathogenComponent createFromNBT(NBTTagCompound nbt) {
				return DurabilityComponent.load(nbt);
			}
			@Override
			public PathogenComponent createFromByteBuf(ByteBuf buf) {
				return DurabilityComponent.deserialize(buf);
			}
		});

		register("spore_dispersal", new Factory() {
			@Override
			public PathogenComponent createFromNBT(NBTTagCompound nbt) {
				return SporeDispersalComponent.load(nbt);
			}
			@Override
			public PathogenComponent createFromByteBuf(ByteBuf buf) {
				return SporeDispersalComponent.deserialize(buf);
			}
		});

		register("growth_rate", new Factory() {
			@Override
			public PathogenComponent createFromNBT(NBTTagCompound nbt) {
				return GrowthRateComponent.load(nbt);
			}
			@Override
			public PathogenComponent createFromByteBuf(ByteBuf buf) {
				return GrowthRateComponent.deserialize(buf);
			}
		});

		register("incubation", new Factory() {
			@Override
			public PathogenComponent createFromNBT(NBTTagCompound nbt) {
				return IncubationComponent.load(nbt);
			}
			@Override
			public PathogenComponent createFromByteBuf(ByteBuf buf) {
				return IncubationComponent.deserialize(buf);
			}
		});

		// Symptom components
		register("symptom_vomit", new Factory() {
			@Override
			public PathogenComponent createFromNBT(NBTTagCompound nbt) {
				return VomitSymptomComponent.load(nbt);
			}
			@Override
			public PathogenComponent createFromByteBuf(ByteBuf buf) {
				return VomitSymptomComponent.deserialize(buf);
			}
		});

		register("symptom_damage", new Factory() {
			@Override
			public PathogenComponent createFromNBT(NBTTagCompound nbt) {
				return DamageSymptomComponent.load(nbt);
			}
			@Override
			public PathogenComponent createFromByteBuf(ByteBuf buf) {
				return DamageSymptomComponent.deserialize(buf);
			}
		});

		// Potion symptom components (all use same loader)
		Factory potionFactory = new Factory() {
			@Override
			public PathogenComponent createFromNBT(NBTTagCompound nbt) {
				return PotionSymptomComponent.load(nbt);
			}
			@Override
			public PathogenComponent createFromByteBuf(ByteBuf buf) {
				return PotionSymptomComponent.deserialize(buf);
			}
		};

		register("symptom_slowness", potionFactory);
		register("symptom_weakness", potionFactory);
		register("symptom_nausea", potionFactory);
		register("symptom_hunger", potionFactory);
		register("symptom_blindness", potionFactory);
		register("symptom_poison", potionFactory);
		register("symptom_wither", potionFactory);

		// Rash symptom
		register("symptom_rash", new Factory() {
			@Override
			public PathogenComponent createFromNBT(NBTTagCompound nbt) {
				return RashSymptomComponent.load(nbt);
			}
			@Override
			public PathogenComponent createFromByteBuf(ByteBuf buf) {
				return RashSymptomComponent.deserialize(buf);
			}
		});

		// View effect symptoms
		Factory viewEffectFactory = new Factory() {
			@Override
			public PathogenComponent createFromNBT(NBTTagCompound nbt) {
				return ViewEffectSymptomComponent.load(nbt);
			}
			@Override
			public PathogenComponent createFromByteBuf(ByteBuf buf) {
				return ViewEffectSymptomComponent.deserialize(buf);
			}
		};
		register("symptom_view_paranoia", viewEffectFactory);
		register("symptom_view_tunnel_vision", viewEffectFactory);
		register("symptom_view_blindness", viewEffectFactory);
		register("symptom_view_hallucination", viewEffectFactory);
		register("symptom_view_fever", viewEffectFactory);
		register("symptom_view_blood", viewEffectFactory);
	}

	/**
	 * Registers a component factory.
	 */
	public static void register(String key, Factory factory) {
		factories.put(key, factory);
	}

	/**
	 * Creates a component from NBT data.
	 */
	public static PathogenComponent createFromNBT(String key, NBTTagCompound nbt) {
		Factory factory = factories.get(key);
		return factory == null ? null : factory.createFromNBT(nbt);
	}

	/**
	 * Creates a component from ByteBuf data.
	 */
	public static PathogenComponent createFromByteBuf(String key, ByteBuf buf) {
		Factory factory = factories.get(key);
		return factory == null ? null : factory.createFromByteBuf(buf);
	}

	/**
	 * Checks if a component key is registered.
	 */
	public static boolean isRegistered(String key) {
		return factories.containsKey(key);
	}
}

