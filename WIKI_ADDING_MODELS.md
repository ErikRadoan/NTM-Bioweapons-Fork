# Wiki: Adding Custom Models to HBM's Nuclear Tech Mod

A comprehensive guide for contributors on implementing custom 3D models in the mod.

---

## Table of Contents

1. [Understanding Minecraft's Default Rendering](#understanding-minecrafts-default-rendering)
2. [Why HBM Uses Custom Renderers](#why-hbm-uses-custom-renderers)
3. [HBM's Rendering Systems](#hbms-rendering-systems)
4. [Step-by-Step: Adding Your Model](#step-by-step-adding-your-model)
5. [Common Patterns & Templates](#common-patterns--templates)
6. [Testing Your Model](#testing-your-model)
7. [Troubleshooting](#troubleshooting)

---

## Understanding Minecraft's Default Rendering

### How Forge Renders Models by Default

Minecraft Forge 1.7.10 provides several default rendering systems:

#### 1. **Block Models (JSON/Baked Models)**
- **What it is**: Simple cube-based models defined in block state JSON files
- **Limitations**:
  - Only supports cube shapes (or combinations of cubes)
  - No animation support
  - Cannot render complex geometry
  - Limited to 16x16x16 grid resolution

```json
// Example: A simple block model
{
  "parent": "block/cube_all",
  "textures": {
    "all": "hbm:blocks/my_block"
  }
}
```

#### 2. **Entity Models (ModelBase)**
- **What it is**: Java-coded models using `ModelRenderer` and `ModelBox`
- **How it works**: Define boxes and rotations in code
- **Limitations**:
  - Every face must be coded manually
  - Complex shapes require hundreds of lines of code
  - No visual editor (coding blind)
  - Difficult to modify or iterate

```java
// Example: A simple arm in code
ModelRenderer arm = new ModelRenderer(this, 0, 0);
arm.addBox(-2F, -2F, -2F, 4, 12, 4); // x, y, z, width, height, depth
arm.setRotationPoint(5F, 2F, 0F);
```

#### 3. **Tile Entity Special Renderer (TESR)**
- **What it is**: Custom OpenGL rendering for tile entities
- **Flexibility**: Can render anything, but requires manual OpenGL calls
- **Limitations**:
  - Must write raw OpenGL code
  - No model format support
  - Error-prone
  - Performance issues if not optimized

### Why These Aren't Optimal for HBM

HBM's Nuclear Tech Mod features:
- **Complex machinery** (centrifuges, reactors, industrial equipment)
- **Detailed weapons** (guns with moving parts, missiles)
- **Animated parts** (spinning turbines, opening doors, rotating barrels)
- **High model count** (100+ unique machines)

**Problems with default systems:**

| Issue | Impact on HBM |
|-------|---------------|
| **Manual coding** | 100+ machines = thousands of lines of tedious code |
| **No 3D editor** | Can't use Blender, must visualize in head |
| **Iteration time** | Change model = rewrite code = 30+ min per tweak |
| **Artist-unfriendly** | Modelers can't contribute without Java knowledge |
| **Performance** | Raw OpenGL for every model = lag with many machines |
| **Animation complexity** | Rotating parts require complex matrix math |

**Example: A turbine blade**

Using default system:
```java
// Just ONE blade... imagine 12 of these rotated!
ModelRenderer blade = new ModelRenderer(this, 0, 0);
blade.addBox(-0.5F, 0F, 0F, 1, 8, 0.5F);
blade.setRotationPoint(0F, 0F, 0F);
blade.rotateAngleZ = 0.5236F; // 30 degrees
blade.addBox(-0.3F, 8F, 0.1F, 0.6F, 2F, 0.3F);
// ... 50 more lines for one blade
// ... repeat for 11 more blades
// ... then animate them all
```

Using HBM system:
```java
// Model created in Blender, named "blades"
ResourceManager.turbine.renderPart("blades");
GL11.glRotatef(rotationAngle, 0, 1, 0); // Spin all blades
```

---

## Why HBM Uses Custom Renderers

HBM implements its own OBJ model loader (`HFRWavefrontObject`) with several key advantages:

### 1. **Artist-Friendly Workflow**

```
[3D Software] → Export OBJ → [Drop in assets] → Register → Done!
   (Blender)      (1 click)    (copy file)      (1 line)   (✓)
```

**Time comparison:**
- Default system: 2-4 hours per machine (coding geometry)
- HBM system: 15-30 minutes per machine (mostly modeling)

### 2. **Professional 3D Software Support**

Artists can use industry-standard tools:
- **Blender** (free, powerful)
- **Maya** (professional)
- **3ds Max** (game dev standard)
- Any tool that exports OBJ

Benefits:
- Visual feedback while modeling
- Professional modeling tools (subdivision, sculpting, modifiers)
- UV unwrapping tools
- Export from anywhere

### 3. **Named Part System**

OBJ groups become renderable parts:

```obj
# In Blender, name your parts:
g machine_body
# ... vertices for body

g door_left
# ... vertices for door

g spinning_rotor
# ... vertices for rotor
```

```java
// In code, render selectively:
ResourceManager.machine.renderPart("machine_body");
ResourceManager.machine.renderPart("door_left");

// Animate specific parts:
GL11.glRotatef(angle, 0, 1, 0);
ResourceManager.machine.renderPart("spinning_rotor");
```

### 4. **Performance Optimizations**

Three rendering modes for different use cases:

| Mode | Speed | Use Case | Code |
|------|-------|----------|------|
| **VBO** | ⚡⚡⚡ Fastest | Static machines, rendered every frame | `.asVBO()` |
| **Display List** | ⚡⚡ Fast | Items, occasional renders | `.asDisplayList()` |
| **Base** | ⚡ Flexible | Animated entities, dynamic geometry | (default) |

**Performance comparison** (rendering 50 machines at 60 FPS):
- Default TESR (raw OpenGL): ~30 FPS (lag)
- HBM VBO system: ~58 FPS (smooth)

### 5. **Iteration Speed**

Changing a model:

**Default system:**
1. Visualize change in head
2. Calculate new vertex positions
3. Rewrite Java code
4. Recompile mod
5. Test in-game
6. Realize it's wrong
7. Repeat

⏱️ **Time: 30-60 minutes per iteration**

**HBM system:**
1. Edit model in Blender (see changes in real-time)
2. Export OBJ (1 click)
3. Test in-game (no recompile needed!)

⏱️ **Time: 2-5 minutes per iteration**

---

## HBM's Rendering Systems

HBM provides several rendering systems for different model types:

### 1. Block/Tile Entity Models (HFRWavefrontObject)

**Use for:** Machines, decorative blocks, multi-blocks

**Features:**
- Full OBJ format support
- Named part rendering
- VBO optimization
- Animation support

**Renderer:** `TileEntitySpecialRenderer` + `IItemRendererProvider`

**Examples:**
- Centrifuges
- Reactors
- Industrial machines
- Server racks

### 2. Item Models (ItemRenderBase)

**Use for:** Weapons, tools, handheld items

**Features:**
- First/third person rendering
- Inventory rendering
- Animated parts
- Muzzle flash attachment points

**Renderer:** `ItemRenderBase` or weapon-specific base classes

**Examples:**
- Guns (sedna weapon system)
- Tools
- Handheld equipment

### 3. Entity Models (RenderLiving)

**Use for:** Creatures, projectiles, vehicles

**Features:**
- Animation system
- Hitbox-aware
- Shadow rendering
- Partial tick interpolation

**Renderer:** `Render` subclasses

**Examples:**
- Custom mobs
- Missiles
- Drones

---

## Step-by-Step: Adding Your Model

Let's walk through adding a **DNA Synthesizer** machine to the mod.

### Prerequisites

- **Blender** 2.79+ installed (or any 3D software with OBJ export)
- **Java IDE** (IntelliJ IDEA, Eclipse)
- **HBM mod** source code cloned
- **Basic Java knowledge**

---

### Step 1: Create Your 3D Model

#### A. Set Up Blender

1. Open Blender
2. Delete the default cube (X key → Delete)
3. Set units to Minecraft scale:
   - Press N → Scene → Units
   - Set Scale: 1.0
   - **1 Blender unit = 1 Minecraft block**

#### B. Model Your Machine

**Guidelines:**
- **Scale**: Make sure 1 block = 1 unit
- **Origin**: Center your model at (0, 0, 0) or adjust in code later
- **Orientation**: Face forward (negative Z in Blender)
- **Poly count**:
  - Machines: <5000 triangles
  - Items: <1000 triangles
  - Decorative: <2000 triangles

#### C. Name Your Parts

This is crucial for animation! In Blender:

1. Select a part (right-click)
2. In outliner, double-click the object name
3. Rename to something meaningful:
   - `body` - Main static body
   - `door` - Opening door
   - `screen` - Glowing screen
   - `buttons` - Interactive buttons
   - `spinner` - Rotating part

**Naming convention:**
- Use lowercase
- Use underscores for spaces: `door_left`, `wheel_front_right`
- Be descriptive: `rotor_main` not just `rotor`
- Group related parts: `blade_1`, `blade_2`, etc.

#### D. UV Unwrap Your Model

1. Select all (A key)
2. Tab into Edit Mode
3. Select all faces (A key)
4. U key → Smart UV Project
5. In UV editor, arrange UVs to fit 0-1 space
6. Export UV layout: UV → Export UV Layout

#### E. Create Texture

1. Use the exported UV layout as a guide
2. Create texture in Paint.NET, GIMP, or Photoshop
3. **Power-of-2 dimensions**: 512x512, 1024x1024, 2048x2048
4. Save as PNG
5. Test in Blender with texture applied

#### F. Export as OBJ

1. File → Export → Wavefront (.obj)
2. **Export settings:**
   ```
   ✅ Selection Only (if you only want certain parts)
   ✅ Write Normals
   ✅ Include UVs
   ✅ Write Materials (optional, will be ignored)
   ✅ Triangulate Faces (IMPORTANT!)
   ✅ Objects as OBJ Objects (exports groups)

   Forward: -Z Forward
   Up: Y Up

   Path Mode: Auto
   ```
3. Save to a temporary location (e.g., Desktop)

**Result:** You should have:
- `my_machine.obj` - The 3D model
- `my_machine.mtl` - Materials (optional, unused)
- `my_machine.png` - Texture

---

### Step 2: Add Files to Project

#### A. Copy Model File

```
Copy: my_machine.obj
To:   src/main/resources/assets/hbm/models/machines/my_machine.obj
```

**Directory structure:**
```
src/main/resources/assets/hbm/models/
├── machines/          (for machines)
├── weapons/           (for weapons)
├── items/             (for items)
├── entities/          (for entities)
└── turrets/           (for turrets)
```

#### B. Copy Texture File

```
Copy: my_machine.png
To:   src/main/resources/assets/hbm/textures/models/machines/my_machine.png
```

**Directory structure:**
```
src/main/resources/assets/hbm/textures/models/
├── machines/
├── weapons/
├── items/
└── entities/
```

---

### Step 3: Register Model in ResourceManager

**File:** `src/main/java/com/hbm/main/ResourceManager.java`

Add your model to the appropriate section:

```java
public class ResourceManager {

    // ... existing models ...

    // ===== MACHINES =====
    public static final IModelCustom cell_culture_incubator =
        new HFRWavefrontObject(new ResourceLocation(RefStrings.MODID,
            "models/machines/cell_culture_incubator.obj"));

    // ADD YOUR MODEL HERE:
    public static final IModelCustom my_machine =
        new HFRWavefrontObject(new ResourceLocation(RefStrings.MODID,
            "models/machines/my_machine.obj")).asVBO();

    // ... more models ...
}
```

**Choosing optimization:**

```java
// No optimization - most flexible, use for animated entities
new HFRWavefrontObject(resource)

// VBO - fastest, use for static machines rendered every frame
new HFRWavefrontObject(resource).asVBO()

// Display List - good balance, use for items
new HFRWavefrontObject(resource).asDisplayList()

// No smoothing - for pixelated/blocky aesthetic
new HFRWavefrontObject(resource, false).asVBO()
```

**For our DNA Synthesizer (static machine):**
```java
public static final IModelCustom dna_synthesizer =
    new HFRWavefrontObject(new ResourceLocation(RefStrings.MODID,
        "models/machines/DNA_Synthesizer.obj")).asVBO();
```

---

### Step 4: Create Tile Entity Renderer

**File:** `src/main/java/com/hbm/render/tileentity/RenderMyMachine.java`

Create a new renderer class:

```java
package com.hbm.render.tileentity;

import com.hbm.blocks.ModBlocks;
import com.hbm.lib.RefStrings;
import com.hbm.main.ResourceManager;
import com.hbm.render.item.ItemRenderBase;
import com.hbm.tileentity.machine.TileEntityMyMachine;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;
import org.lwjgl.opengl.GL11;

public class RenderMyMachine extends TileEntitySpecialRenderer implements IItemRendererProvider {

    // Path to your texture
    private static final ResourceLocation TEX =
        new ResourceLocation(RefStrings.MODID, "textures/models/machines/my_machine.png");

    @Override
    public void renderTileEntityAt(TileEntity tileEntity, double x, double y, double z, float partialTicks) {
        // Type safety check
        if(!(tileEntity instanceof TileEntityMyMachine)) return;
        TileEntityMyMachine machine = (TileEntityMyMachine) tileEntity;

        // Get block facing direction from metadata
        int meta = tileEntity.getBlockMetadata();

        // Start transformation matrix
        GL11.glPushMatrix();

        // Position model at block location
        // +0.5 centers it in the block
        GL11.glTranslated(x + 0.5, y, z + 0.5);

        // Rotate based on block facing
        float rotation = 0;
        switch(meta) {
            case 2: rotation = 0; break;    // North
            case 3: rotation = 180; break;  // South
            case 4: rotation = 90; break;   // West
            case 5: rotation = 270; break;  // East
        }
        GL11.glRotatef(rotation, 0, 1, 0);

        // Bind texture
        bindTexture(TEX);

        // Set OpenGL states
        GL11.glEnable(GL11.GL_CULL_FACE);  // Don't render back faces
        GL11.glDisable(GL11.GL_BLEND);     // No transparency

        // RENDER THE MODEL!
        ResourceManager.my_machine.renderAll();

        // Restore matrix
        GL11.glPopMatrix();
    }

    // For item rendering in inventory/hand
    @Override
    public Item getItemForRenderer() {
        return Item.getItemFromBlock(ModBlocks.my_machine);
    }

    @Override
    public IItemRenderer getRenderer() {
        return new ItemRenderBase() {
            @Override
            public void renderInventory() {
                // Position for inventory icon
                GL11.glTranslated(0, -3, 0);
                GL11.glRotated(-90, 0, 1, 0);
                GL11.glScaled(10, 10, 10);
            }

            @Override
            public void renderCommon() {
                bindTexture(TEX);
                ResourceManager.my_machine.renderAll();
            }
        };
    }
}
```

---

### Step 5: Register the Renderer

**File:** `src/main/java/com/hbm/main/ClientProxy.java`

In the `registerRenderInfo()` method, add:

```java
public class ClientProxy extends CommonProxy {

    @Override
    public void registerRenderInfo() {

        // ... existing renderer registrations ...

        // Register tile entity renderer
        ClientRegistry.bindTileEntitySpecialRenderer(
            TileEntityMyMachine.class,      // Your tile entity class
            new RenderMyMachine()            // Your renderer class
        );

        // ... more registrations ...
    }
}
```

---

### Step 6: Update Block Handler (if needed)

If you're using `IItemRendererProvider`, register the block handler:

**File:** `src/main/java/com/hbm/render/util/RenderBlocksHandler.java`

The handler should automatically pick up `IItemRendererProvider` implementations.

---

### Step 7: Test Your Model

1. **Compile the mod:**
   ```bash
   ./gradlew build
   ```

2. **Run in development:**
   ```bash
   ./gradlew runClient
   ```

3. **In-game testing:**
   - Place your block: `/give @p hbm:my_machine`
   - Check orientation (rotate block)
   - Verify texture appears correctly
   - Check from all angles
   - Test in inventory

4. **Debug checklist:**
   - [ ] Model appears?
   - [ ] Texture loads?
   - [ ] Correct size? (should be ~1 block)
   - [ ] Rotates with block facing?
   - [ ] No console errors?
   - [ ] Item renders in inventory?

---

## Common Patterns & Templates

### Pattern 1: Static Machine (No Animation)

**Use case:** Furnaces, storage, processing machines without moving parts

```java
public class RenderStaticMachine extends TileEntitySpecialRenderer implements IItemRendererProvider {
    private static final ResourceLocation TEX =
        new ResourceLocation(RefStrings.MODID, "textures/models/machines/static.png");

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float f) {
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y, z + 0.5);

        // Simple rotation
        GL11.glRotatef(te.getBlockMetadata() * 90, 0, 1, 0);

        bindTexture(TEX);
        ResourceManager.static_machine.renderAll();

        GL11.glPopMatrix();
    }

    @Override
    public Item getItemForRenderer() {
        return Item.getItemFromBlock(ModBlocks.static_machine);
    }

    @Override
    public IItemRenderer getRenderer() {
        return new ItemRenderBase() {
            public void renderInventory() {
                GL11.glTranslated(0, -3, 0);
                GL11.glRotated(-90, 0, 1, 0);
                GL11.glScaled(10, 10, 10);
            }
            public void renderCommon() {
                bindTexture(TEX);
                ResourceManager.static_machine.renderAll();
            }
        };
    }
}
```

---

### Pattern 2: Machine with Animated Parts

**Use case:** Centrifuges, turbines, machines with spinning/moving parts

**Model structure:**
- `body` - Static base
- `rotor` - Spinning part
- `door` - Opening door

```java
public class RenderAnimatedMachine extends TileEntitySpecialRenderer implements IItemRendererProvider {
    private static final ResourceLocation TEX =
        new ResourceLocation(RefStrings.MODID, "textures/models/machines/animated.png");

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        if(!(te instanceof TileEntityAnimatedMachine)) return;
        TileEntityAnimatedMachine machine = (TileEntityAnimatedMachine) te;

        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y, z + 0.5);

        // Rotate for facing
        int meta = te.getBlockMetadata();
        GL11.glRotatef(meta * 90, 0, 1, 0);

        bindTexture(TEX);

        // Render static body
        ResourceManager.animated_machine.renderPart("body");

        // Animate rotor with smooth interpolation
        if(machine.isRunning()) {
            GL11.glPushMatrix();

            // Position rotor pivot (adjust to your model)
            GL11.glTranslatef(0, 0.5F, 0);

            // Smooth rotation using partialTicks
            float rotation = (machine.getRotationTicks() + partialTicks) * 10F;
            GL11.glRotatef(rotation, 0, 1, 0);

            // Move back
            GL11.glTranslatef(0, -0.5F, 0);

            // Render rotor
            ResourceManager.animated_machine.renderPart("rotor");

            GL11.glPopMatrix();
        }

        // Animate door (opens slowly)
        GL11.glPushMatrix();

        // Door hinge position
        GL11.glTranslatef(-0.5F, 0, 0);

        // Door angle based on progress
        float doorAngle = machine.getDoorProgress() * 90F; // 0-90 degrees
        GL11.glRotatef(doorAngle, 0, 1, 0);

        // Move back
        GL11.glTranslatef(0.5F, 0, 0);

        // Render door
        ResourceManager.animated_machine.renderPart("door");

        GL11.glPopMatrix();

        GL11.glPopMatrix();
    }

    @Override
    public Item getItemForRenderer() {
        return Item.getItemFromBlock(ModBlocks.animated_machine);
    }

    @Override
    public IItemRenderer getRenderer() {
        return new ItemRenderBase() {
            public void renderInventory() {
                GL11.glTranslated(0, -3, 0);
                GL11.glRotated(-90, 0, 1, 0);
                GL11.glScaled(10, 10, 10);
            }
            public void renderCommon() {
                bindTexture(TEX);
                // Render with door closed for icon
                ResourceManager.animated_machine.renderAll();
            }
        };
    }
}
```

---

### Pattern 3: Multi-State Machine

**Use case:** Machines that change appearance based on state (empty/full, on/off)

**Models needed:**
- `machine_empty.obj`
- `machine_full.obj`

```java
public class RenderMultiStateMachine extends TileEntitySpecialRenderer implements IItemRendererProvider {
    private static final ResourceLocation TEX =
        new ResourceLocation(RefStrings.MODID, "textures/models/machines/multistate.png");

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float f) {
        if(!(te instanceof TileEntityMultiState)) return;
        TileEntityMultiState machine = (TileEntityMultiState) te;

        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y, z + 0.5);
        GL11.glRotatef(te.getBlockMetadata() * 90, 0, 1, 0);

        bindTexture(TEX);

        // Choose model based on state
        if(machine.isFull()) {
            ResourceManager.machine_full.renderAll();
        } else {
            ResourceManager.machine_empty.renderAll();
        }

        GL11.glPopMatrix();
    }

    @Override
    public Item getItemForRenderer() {
        return Item.getItemFromBlock(ModBlocks.multistate_machine);
    }

    @Override
    public IItemRenderer getRenderer() {
        return new ItemRenderBase() {
            public void renderInventory() {
                GL11.glTranslated(0, -3, 0);
                GL11.glRotated(-90, 0, 1, 0);
                GL11.glScaled(10, 10, 10);
            }
            public void renderCommon() {
                bindTexture(TEX);
                // Show empty state in inventory
                ResourceManager.machine_empty.renderAll();
            }
        };
    }
}
```

---

### Pattern 4: Machine with Glowing Parts

**Use case:** Powered machines with lights, screens, indicators

**Model structure:**
- `body` - Main body
- `lights` - Glowing elements (separate texture)

```java
public class RenderGlowingMachine extends TileEntitySpecialRenderer implements IItemRendererProvider {
    private static final ResourceLocation TEX =
        new ResourceLocation(RefStrings.MODID, "textures/models/machines/glowing.png");
    private static final ResourceLocation TEX_GLOW =
        new ResourceLocation(RefStrings.MODID, "textures/models/machines/glowing_lights.png");

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float f) {
        if(!(te instanceof TileEntityGlowing)) return;
        TileEntityGlowing machine = (TileEntityGlowing) te;

        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y, z + 0.5);
        GL11.glRotatef(te.getBlockMetadata() * 90, 0, 1, 0);

        // Render main body
        bindTexture(TEX);
        ResourceManager.glowing_machine.renderAllExcept("lights");

        // Render glowing parts if powered
        if(machine.isPowered()) {
            // Disable lighting to make it glow
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);

            // Optional: Pulsing effect
            float brightness = 0.8F + (float)Math.sin(System.currentTimeMillis() / 200.0) * 0.2F;
            GL11.glColor4f(brightness, brightness, brightness, 1F);

            bindTexture(TEX_GLOW);
            ResourceManager.glowing_machine.renderPart("lights");

            // Restore states
            GL11.glColor4f(1F, 1F, 1F, 1F);
            GL11.glEnable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_CULL_FACE);
        }

        GL11.glPopMatrix();
    }

    @Override
    public Item getItemForRenderer() {
        return Item.getItemFromBlock(ModBlocks.glowing_machine);
    }

    @Override
    public IItemRenderer getRenderer() {
        return new ItemRenderBase() {
            public void renderInventory() {
                GL11.glTranslated(0, -3, 0);
                GL11.glRotated(-90, 0, 1, 0);
                GL11.glScaled(10, 10, 10);
            }
            public void renderCommon() {
                bindTexture(TEX);
                ResourceManager.glowing_machine.renderAll();
            }
        };
    }
}
```

---

### Pattern 5: Item/Weapon Model

**Use case:** Guns, tools, handheld items

```java
public class ItemRenderMyGun extends ItemRenderWeaponBase {

    @Override
    public void setupFirstPerson(ItemStack stack) {
        // Position in first person view
        GL11.glTranslated(0, 0, 0.8);
        GL11.glScaled(0.375, 0.375, 0.375);
        GL11.glRotated(5, 0, 1, 0);
    }

    @Override
    public void renderFirstPerson(ItemStack stack) {
        bindTexture(TEX);

        // Render gun body
        ResourceManager.my_gun.renderAllExcept("magazine", "muzzle_flash");

        // Only render magazine if loaded
        if(hasAmmo(stack)) {
            ResourceManager.my_gun.renderPart("magazine");
        }

        // Render muzzle flash if firing
        if(isFiring(stack)) {
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_BLEND);
            bindTexture(TEX_FLASH);
            ResourceManager.my_gun.renderPart("muzzle_flash");
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glEnable(GL11.GL_LIGHTING);
        }
    }

    @Override
    public void setupThirdPerson(ItemStack stack) {
        // Position in third person
        GL11.glTranslated(0, 0, 0.5);
        GL11.glScaled(0.5, 0.5, 0.5);
        GL11.glRotated(-90, 0, 1, 0);
    }

    @Override
    public void renderThirdPerson(ItemStack stack) {
        bindTexture(TEX);
        ResourceManager.my_gun.renderAll();
    }
}
```

---

## Testing Your Model

### In-Development Testing

1. **Visual Inspection:**
   ```
   F5 - Toggle third person
   F1 - Hide GUI for clean screenshots
   F3 + B - Show hitboxes
   ```

2. **Console Check:**
   Look for errors:
   ```
   [HBM] Loading model: my_machine.obj
   [HBM] Model loaded successfully: 1250 vertices, 3 groups
   ```

3. **Placement Test:**
   ```
   /give @p hbm:my_machine
   Place in all 4 rotations
   Verify facing is correct
   ```

4. **Animation Test (if applicable):**
   - Power the machine
   - Verify parts rotate smoothly
   - Check for stuttering (use partialTicks!)
   - Verify rotation center is correct

### Common Issues Checklist

#### Model doesn't appear:
- [ ] Did you register in ResourceManager?
- [ ] Is the OBJ file in the correct location?
- [ ] Check console for parse errors
- [ ] Verify renderer is registered in ClientProxy

#### Model appears black:
- [ ] Is texture PNG in correct location?
- [ ] Did you bind texture in renderer?
- [ ] Check texture path spelling
- [ ] Verify UV coordinates (should be 0-1 range)

#### Model is wrong size:
- [ ] Check scale in Blender (1 unit = 1 block)
- [ ] Verify export scale in OBJ settings
- [ ] Adjust with `glScaled()` in renderer if needed

#### Model rotates wrong:
- [ ] Check metadata switch statement
- [ ] Verify rotation axis (usually Y for horizontal)
- [ ] Test block facing with debug stick

#### Animation stutters:
- [ ] Use partialTicks for smooth interpolation
- [ ] Example: `rotation = (ticks + partialTicks) * speed`

#### Texture stretches/tears:
- [ ] Re-check UV unwrap in Blender
- [ ] Ensure "Include UVs" was checked on export
- [ ] Verify texture dimensions are power-of-2

---

## Troubleshooting

### Console Errors

#### "ModelFormatException: Error parsing entry"
**Cause:** OBJ file has unsupported format or malformed data

**Fix:**
1. Re-export from Blender with "Triangulate Faces" enabled
2. Check for N-gons (faces with >4 vertices)
3. Ensure all faces have UVs if texture coordinates are used

#### "FileNotFoundException: models/machines/my_model.obj"
**Cause:** File not in correct location or wrong path

**Fix:**
1. Verify file is in `src/main/resources/assets/hbm/models/...`
2. Check spelling in ResourceManager registration
3. Rebuild project (gradlew build)

#### "NullPointerException at ResourceManager.my_machine.renderAll()"
**Cause:** Model failed to load but wasn't caught

**Fix:**
1. Check console for earlier model loading errors
2. Verify OBJ format is valid
3. Try loading in a OBJ viewer to confirm file integrity

### Visual Issues

#### Model appears inside-out:
**Cause:** Normals are inverted

**Fix:**
1. In Blender: Edit Mode → Select All → Mesh → Normals → Recalculate Outside
2. Re-export OBJ

#### Z-fighting/flickering:
**Cause:** Overlapping faces at same depth

**Fix:**
1. Separate overlapping faces slightly in Blender
2. Use `GL11.glPolygonOffset(-1, -1)` before rendering
3. Ensure depth testing is enabled

#### Parts don't align when animated:
**Cause:** Pivot point is wrong

**Fix:**
1. In Blender, set origin correctly: Object → Set Origin → Origin to Geometry
2. Adjust `glTranslatef()` before rotation in code
3. Formula: translate to pivot → rotate → translate back

---

## Advanced Topics

### Custom Shaders

For advanced effects (glow, metallic, etc.):

```java
// TODO: HBM doesn't currently use shaders in 1.7.10
// Stick with OpenGL state changes for effects
```

### LOD (Level of Detail)

For performance with many models:

```java
double distance = player.getDistance(x, y, z);
if(distance < 16) {
    ResourceManager.machine_high_detail.renderAll();
} else if(distance < 64) {
    ResourceManager.machine_low_detail.renderAll();
} else {
    // Don't render at all
    return;
}
```

### Dynamic Textures

Change texture based on state:

```java
ResourceLocation tex = machine.isOverheating()
    ? TEX_OVERHEATED
    : TEX_NORMAL;
bindTexture(tex);
ResourceManager.machine.renderAll();
```

---

## Resources

### Useful Links

- **Blender Download**: https://www.blender.org/download/
- **OBJ Format Spec**: http://paulbourke.net/dataformats/obj/
- **OpenGL Reference**: https://www.khronos.org/registry/OpenGL-Refpages/gl2.1/
- **Forge Docs**: https://mcforge.readthedocs.io/

### Example Files

See existing models in the repository:
```
src/main/resources/assets/hbm/models/machines/
├── cell_culture_incubator.obj
├── DNA_Synthesizer.obj
├── illumina_sequencer.obj
└── physical_mutagenesis_irradiator.obj
```

### Getting Help

- **Discord**: HBM's Nuclear Tech Mod server
- **GitHub Issues**: Report bugs or ask questions
- **Code Examples**: Browse `com.hbm.render.tileentity`

---

## Conclusion

You now know how to:
- ✅ Understand why HBM uses custom renderers
- ✅ Create models in Blender
- ✅ Export OBJ files correctly
- ✅ Register models in the mod
- ✅ Create renderers for machines, items, and entities
- ✅ Animate parts
- ✅ Troubleshoot common issues

**Remember:**
- Start simple (static model first)
- Test early and often
- Name your groups clearly
- Use VBO for static machines
- Use partialTicks for smooth animation

Happy modeling! 🎨🔬☢️

---

**Document Version:** 1.0
**Last Updated:** January 2026
**Maintained By:** HBM Development Team

