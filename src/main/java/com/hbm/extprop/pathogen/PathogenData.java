package com.hbm.extprop.pathogen;

import com.hbm.extprop.pathogen.component.*;
import com.hbm.extprop.pathogen.component.symptom.*;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.NBTTagCompound;

import java.util.*;

/**
 * Modular pathogen data container.
 * Stores pathogen properties as a collection of optional components.
 */
public class PathogenData {

	private final Map<Class<? extends PathogenComponent>, PathogenComponent> components = new HashMap<>();
	private static final Random mutationRandom = new Random();

	// List of component factories for random addition during high-strength mutations
	private static final List<RandomComponentFactory> RANDOM_COMPONENTS = new ArrayList<>();

	static {
		// Register components that can be randomly added
		RANDOM_COMPONENTS.add(() -> PotionSymptomComponent.slowness(0, 0, 20 * 120));
		RANDOM_COMPONENTS.add(() -> PotionSymptomComponent.weakness(0, 0, 20 * 120));
		RANDOM_COMPONENTS.add(() -> PotionSymptomComponent.nausea(0, 0, 20 * 120));
		RANDOM_COMPONENTS.add(() -> PotionSymptomComponent.hunger(0, 0, 20 * 120));
		RANDOM_COMPONENTS.add(() -> PotionSymptomComponent.blindness(20 * 60, 20 * 30, 20 * 180));
		RANDOM_COMPONENTS.add(() -> PotionSymptomComponent.poison(20 * 30, 0, 20 * 120));
		RANDOM_COMPONENTS.add(() -> new VomitSymptomComponent(0, 0, 20 * 60, 200, 20));
		RANDOM_COMPONENTS.add(() -> new DamageSymptomComponent(20 * 60, 20 * 30, 20 * 180, 1.0f, 3.0f, 20));
		RANDOM_COMPONENTS.add(() -> new AirborneComponent(10.0f, 5.0f, 50.0f, 0, 0, 20 * 60));
	}

	@FunctionalInterface
	interface RandomComponentFactory {
		PathogenComponent create();
	}

	public PathogenData() {
	}

	/**
	 * Gets a component by type.
	 */
	public <T extends PathogenComponent> Optional<T> get(Class<T> type) {
		PathogenComponent component = components.get(type);
		return component == null ? Optional.empty() : Optional.of(type.cast(component));
	}

	/**
	 * Gets a component by type, throwing an exception if not present.
	 */
	public <T extends PathogenComponent> T require(Class<T> type) {
		return get(type).orElseThrow(() -> new IllegalStateException("Missing required component: " + type.getSimpleName()));
	}

	/**
	 * Checks if a component is present.
	 */
	public boolean has(Class<? extends PathogenComponent> type) {
		return components.containsKey(type);
	}

	/**
	 * Adds or replaces a component.
	 */
	public <T extends PathogenComponent> PathogenData add(T component) {
		components.put(component.getType(), component);
		return this;
	}

	/**
	 * Removes a component.
	 */
	public void remove(Class<? extends PathogenComponent> type) {
		components.remove(type);
	}

	/**
	 * Gets all components.
	 */
	public Collection<PathogenComponent> getAllComponents() {
		return Collections.unmodifiableCollection(components.values());
	}

	/**
	 * Gets the incubation time for this pathogen.
	 * @return Incubation time in ticks, or 0 if no incubation component
	 */
	public int getIncubationTime() {
		return get(IncubationComponent.class)
			.map(IncubationComponent::getIncubationTime)
			.orElse(0);
	}

	/**
	 * Gets all symptom components.
	 */
	public List<ISymptom> getSymptoms() {
		List<ISymptom> symptoms = new ArrayList<>();
		for (PathogenComponent component : components.values()) {
			if (component instanceof ISymptom) {
				symptoms.add((ISymptom) component);
			}
		}
		return symptoms;
	}

	/**
	 * Mutates all mutatable components based on radiation strength.
	 * At strength 10+, there's a 5% chance to add a random new component.
	 *
	 * @param strength Radiation strength (1-10+)
	 * @return true if pathogen survived mutation, false if it died
	 */
	public boolean mutate(int strength) {
		// Calculate durability factor for death chance
		float durabilityFactor = 0.5F;
		Optional<DurabilityComponent> durabilityOpt = get(DurabilityComponent.class);
		if (durabilityOpt.isPresent()) {
			durabilityFactor = durabilityOpt.get().getDurabilityFactor();
		}

		// Calculate death chance based on radiation and durability
		float strengthFactor = (float)(Math.log10(Math.min(strength, 10) + 1) / Math.log10(11));
		float baseDeathChance = 0.05F + (strengthFactor * 0.55F);
		float finalDeathChance = baseDeathChance * (1.0F - durabilityFactor);

		if (mutationRandom.nextFloat() < finalDeathChance) {
			return false; // Pathogen died during mutation
		}

		// Create mutation context
		MutationContext ctx = new MutationContext(strength, mutationRandom, durabilityFactor);

		// Mutate all mutatable components (includes ISymptom start times)
		for (PathogenComponent component : components.values()) {
			if (component instanceof Mutatable) {
				((Mutatable) component).mutate(ctx);
			}
		}

		// At strength 10+, 5% chance to add a random new component
		if (strength >= 10 && mutationRandom.nextFloat() < 0.05f) {
			addRandomComponent();
		}

		return true; // Pathogen survived
	}

	/**
	 * Attempts to inherit a random component from another pathogen.
	 * The component is copied with its current values.
	 * Will not inherit: DNA, Incubation, Durability, Transmissibility (core components)
	 *
	 * @param donor The pathogen to potentially inherit from
	 * @return true if a component was inherited
	 */
	public boolean tryInheritComponent(PathogenData donor) {
		if (donor == null) return false;

		// Collect inheritable components (symptoms and transmission-related, not core)
		List<PathogenComponent> inheritable = new ArrayList<>();
		for (PathogenComponent comp : donor.getAllComponents()) {
			// Skip core components that define the pathogen's identity
			if (comp instanceof DNAComponent) continue;
			if (comp instanceof IncubationComponent) continue;
			if (comp instanceof DurabilityComponent) continue;
			if (comp instanceof TransmissibilityComponent) continue;

			// Only inherit if we don't already have this component type
			if (!has(comp.getType())) {
				inheritable.add(comp);
			}
		}

		if (inheritable.isEmpty()) return false;

		// Pick a random component to inherit
		PathogenComponent toInherit = inheritable.get(mutationRandom.nextInt(inheritable.size()));
		add(toInherit.copy());
		return true;
	}

	/**
	 * Attempts to add a random component that the pathogen doesn't already have.
	 */
	private void addRandomComponent() {
		// Shuffle the list to try random components
		List<RandomComponentFactory> shuffled = new ArrayList<>(RANDOM_COMPONENTS);
		Collections.shuffle(shuffled, mutationRandom);

		for (RandomComponentFactory factory : shuffled) {
			PathogenComponent newComponent = factory.create();
			// Only add if we don't already have this component type
			if (!has(newComponent.getType())) {
				add(newComponent);
				return;
			}
		}
	}

	/**
	 * Saves all components to NBT.
	 */
	public void save(NBTTagCompound nbt) {
		NBTTagCompound componentsTag = new NBTTagCompound();
		for (PathogenComponent component : components.values()) {
			NBTTagCompound componentTag = new NBTTagCompound();
			component.save(componentTag);
			componentsTag.setTag(component.getKey(), componentTag);
		}
		nbt.setTag("components", componentsTag);
	}

	/**
	 * Loads components from NBT.
	 */
	public static PathogenData load(NBTTagCompound nbt) {
		PathogenData data = new PathogenData();

		if (nbt.hasKey("components")) {
			NBTTagCompound componentsTag = nbt.getCompoundTag("components");
			@SuppressWarnings("unchecked")
			Set<String> keys = componentsTag.func_150296_c();
			for (String key : keys) {
				NBTTagCompound componentTag = componentsTag.getCompoundTag(key);
				PathogenComponent component = ComponentRegistry.createFromNBT(key, componentTag);
				if (component != null) {
					data.add(component);
				}
			}
		}

		return data;
	}

	/**
	 * Serializes all components to ByteBuf.
	 */
	public void serialize(ByteBuf buf) {
		buf.writeInt(components.size());
		for (PathogenComponent component : components.values()) {
			byte[] keyBytes = component.getKey().getBytes();
			buf.writeInt(keyBytes.length);
			buf.writeBytes(keyBytes);
			component.serialize(buf);
		}
	}

	/**
	 * Deserializes components from ByteBuf.
	 */
	public static PathogenData deserialize(ByteBuf buf) {
		PathogenData data = new PathogenData();

		int componentCount = buf.readInt();
		for (int i = 0; i < componentCount; i++) {
			int keyLength = buf.readInt();
			byte[] keyBytes = new byte[keyLength];
			buf.readBytes(keyBytes);
			String key = new String(keyBytes);
			PathogenComponent component = ComponentRegistry.createFromByteBuf(key, buf);
			if (component != null) {
				data.add(component);
			}
		}

		return data;
	}

	/**
	 * Creates a deep copy of this PathogenData.
	 */
	public PathogenData copy() {
		PathogenData copy = new PathogenData();
		for (PathogenComponent component : components.values()) {
			copy.add(component.copy());
		}
		return copy;
	}

	// Convenience methods for common component access

	public float getTransmissibilityProbability() {
		return get(TransmissibilityComponent.class)
			.map(TransmissibilityComponent::getTransmissibilityProbability)
			.orElse(0.0F);
	}

	public float getAirborneRateProbability() {
		return get(AirborneComponent.class)
			.map(AirborneComponent::getAirborneRateProbability)
			.orElse(0.0F);
	}

	public double getAirborneRange() {
		return get(DurabilityComponent.class)
			.map(DurabilityComponent::getAirborneRange)
			.orElse(1.0);
	}

	public String getDNA() {
		return get(DNAComponent.class)
			.map(DNAComponent::getDnaSequence)
			.orElse("");
	}
}

