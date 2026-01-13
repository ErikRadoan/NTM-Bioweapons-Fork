# Modular Pathogen System

## Overview

The modular pathogen system allows different pathogen types (viruses, bacteria, fungi, parasites, etc.) to have different sets of properties through a **component-based architecture**. This solves the problem of having viral-specific properties (like "airborne rate" and "DNA") forced onto all pathogen types.

## Architecture

### Core Classes

- **`PathogenComponent`** - Base interface for all components
- **`Mutatable`** - Interface for components that can mutate
- **`MutationContext`** - Context object passed during mutation
- **`PathogenData`** - Container for modular components
- **`ComponentRegistry`** - Registry for component factories

### Built-in Components

1. **`DNAComponent`** - Genetic material (for viruses/bacteria)
2. **`TransmissibilityComponent`** - Contact transmission (most pathogens)
3. **`AirborneComponent`** - Airborne transmission (viruses/bacteria)
4. **`DurabilityComponent`** - Environmental persistence (affects mutation survival)
5. **`SporeDispersalComponent`** - Fungal spore transmission (fungi only)

## Usage

### Creating a New Pathogen

#### Option 1: Legacy System (Deprecated)

```java
public class PathogenFlu extends Pathogen {
    @Override
    protected PathogenProperties createDefaultProperties() {
        return new PathogenProperties(
            "ATCGATCG", // DNA
            5.0F, 5.0F, 30.0F, // current values
            2.0F, 50.0F, // transmissibility min/max
            1.0F, 50.0F, // airborne min/max
            10.0F, 60.0F // durability min/max
        );
    }
}
```

#### Option 2: Modular System (Recommended)

```java
public class PathogenFluModular extends Pathogen {
    @Override
    protected PathogenData createDefaultData() {
        PathogenData data = new PathogenData();

        data.add(new DNAComponent("ATCGATCG"));
        data.add(new TransmissibilityComponent(5.0F, 2.0F, 50.0F));
        data.add(new AirborneComponent(5.0F, 1.0F, 50.0F));
        data.add(new DurabilityComponent(30.0F, 10.0F, 60.0F));

        return data;
    }
}
```

### Creating a Fungal Pathogen

Fungi don't have DNA and use spore dispersal instead of airborne transmission:

```java
public class PathogenFungal extends Pathogen {
    @Override
    protected PathogenData createDefaultData() {
        PathogenData data = new PathogenData();

        // No DNA component - fungi have different genetic material
        data.add(new SporeDispersalComponent(20.0F, 40.0F, 10.0F, 60.0F, 20.0F, 80.0F));
        data.add(new TransmissibilityComponent(3.0F, 1.0F, 70.0F));
        data.add(new DurabilityComponent(60.0F, 40.0F, 90.0F));

        return data;
    }

    @Override
    public double getAirborneRange() {
        // Use spore-specific range calculation
        return getComponent(SporeDispersalComponent.class)
            .map(SporeDispersalComponent::getEffectiveRange)
            .orElse(1.0);
    }
}
```

## Creating Custom Components

### Step 1: Define the Component

```java
public class BiofilmComponent implements PathogenComponent, Mutatable {
    private float thickness;
    private float minThickness;
    private float maxThickness;

    public BiofilmComponent(float thickness, float min, float max) {
        this.thickness = clamp(thickness, min, max);
        this.minThickness = min;
        this.maxThickness = max;
    }

    @Override
    public void mutate(MutationContext ctx) {
        float maxChange = ctx.getMaxChange();
        float delta = (ctx.random.nextFloat() * 2.0F - 1.0F) * maxChange;
        this.thickness = clamp(this.thickness + delta, minThickness, maxThickness);
    }

    @Override
    public String getKey() {
        return "biofilm";
    }

    @Override
    public Class<? extends PathogenComponent> getType() {
        return BiofilmComponent.class;
    }

    @Override
    public void save(NBTTagCompound nbt) {
        nbt.setFloat("thickness", this.thickness);
        nbt.setFloat("minThickness", this.minThickness);
        nbt.setFloat("maxThickness", this.maxThickness);
    }

    @Override
    public void serialize(ByteBuf buf) {
        buf.writeFloat(this.thickness);
        buf.writeFloat(this.minThickness);
        buf.writeFloat(this.maxThickness);
    }

    @Override
    public PathogenComponent copy() {
        return new BiofilmComponent(this.thickness, this.minThickness, this.maxThickness);
    }

    public static BiofilmComponent load(NBTTagCompound nbt) {
        return new BiofilmComponent(
            nbt.getFloat("thickness"),
            nbt.getFloat("minThickness"),
            nbt.getFloat("maxThickness")
        );
    }

    public static BiofilmComponent deserialize(ByteBuf buf) {
        return new BiofilmComponent(buf.readFloat(), buf.readFloat(), buf.readFloat());
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
```

### Step 2: Register the Component

In `ComponentRegistry.java`:

```java
register("biofilm", new Factory() {
    @Override
    public PathogenComponent createFromNBT(NBTTagCompound nbt) {
        return BiofilmComponent.load(nbt);
    }

    @Override
    public PathogenComponent createFromByteBuf(ByteBuf buf) {
        return BiofilmComponent.deserialize(buf);
    }
});
```

### Step 3: Use in Pathogen

```java
public class PathogenBacterial extends Pathogen {
    @Override
    protected PathogenData createDefaultData() {
        PathogenData data = new PathogenData();

        data.add(new DNAComponent("GCTAGCTA"));
        data.add(new BiofilmComponent(50.0F, 20.0F, 80.0F));
        data.add(new TransmissibilityComponent(10.0F, 5.0F, 60.0F));

        return data;
    }
}
```

## Accessing Components

### In Pathogen Classes

```java
// Check if component exists
if(this.data.has(DNAComponent.class)) {
    // ...
}

// Get component (Optional)
Optional<DNAComponent> dnaOpt = this.data.get(DNAComponent.class);
dnaOpt.ifPresent(dna -> {
    String sequence = dna.getDnaSequence();
});

// Require component (throws if missing)
DNAComponent dna = this.data.require(DNAComponent.class);
String sequence = dna.getDnaSequence();

// Using getComponent helper
Optional<SporeDispersalComponent> sporeOpt = getComponent(SporeDispersalComponent.class);
```

### In External Code (Machines, etc.)

```java
Pathogen pathogen = ...; // from item/entity

// Check which system is in use
if(pathogen.getData() != null) {
    // New modular system
    PathogenData data = pathogen.getData();

    if(data.has(DNAComponent.class)) {
        String dna = data.get(DNAComponent.class).get().getDnaSequence();
    }
} else if(pathogen.getProperties() != null) {
    // Legacy system
    PathogenProperties props = pathogen.getProperties();
    String dna = props.getDna();
}

// Or use the compatibility methods
float transmissibility = pathogen.getTransmissibility();
double range = pathogen.getAirborneRange();
```

## Mutation System

Both systems support mutation through radiation:

```java
// Legacy system
boolean survived = properties.mutate(radiationStrength);

// New modular system
boolean survived = data.mutate(radiationStrength);
```

The mutation system automatically:
- Calculates death chance based on durability
- Mutates all `Mutatable` components
- Clamps values to min/max ranges
- Uses logarithmic scaling for realistic behavior

## Migration Guide

### Updating Existing Code

1. **Pathogen implementations**: Keep using `createDefaultProperties()` for now, or add `createDefaultData()` to use the new system
2. **Machine code**: Use the compatibility methods (`getTransmissibility()`, `getAirborneRange()`, etc.) which work with both systems
3. **New features**: Use the modular system for maximum flexibility

### Backward Compatibility

- Old saves with `PathogenProperties` load correctly
- Network packets handle both systems
- NBT serialization preserves which system is used
- Existing pathogen implementations continue to work

## Benefits

1. **Flexibility**: Different pathogen types can have completely different properties
2. **Extensibility**: Easy to add new components without modifying core classes
3. **Type Safety**: Component access is type-safe with generics
4. **Clean Code**: Each component is self-contained with its own logic
5. **Modularity**: Mix and match components as needed
6. **Backward Compatible**: Legacy system still works

## Examples

See:
- `PathogenFluModular.java` - Viral pathogen with DNA and airborne transmission
- `PathogenFungalInfection.java` - Fungal pathogen with spore dispersal
- `PathogenFlu.java` - Legacy implementation for comparison

