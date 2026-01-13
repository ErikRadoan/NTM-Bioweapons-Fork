# HBM Model Renderer System - Comprehensive Documentation

## Table of Contents
1. [Overview](#overview)
2. [Architecture](#architecture)
3. [Advantages Over Default System](#advantages-over-default-system)
4. [Core Components](#core-components)
5. [Model Format Support](#model-format-support)
6. [How to Use](#how-to-use)
7. [Rendering Methods](#rendering-methods)
8. [Performance Optimizations](#performance-optimizations)
9. [Best Practices](#best-practices)
10. [Examples](#examples)

---

## Overview

The HBM Model Renderer System is a custom OBJ model loader and rendering pipeline designed for Minecraft Forge 1.7.10. It provides enhanced functionality over the default Minecraft/Forge rendering system, particularly for complex 3D models with multiple parts.

**Primary Class:** `HFRWavefrontObject` (extends Forge's IModelCustom)

---

## Architecture

### Class Hierarchy

```
IModelCustom (Forge Interface)
    └── IModelCustomNamed (HBM Interface)
        ├── HFRWavefrontObject (Base OBJ loader)
        ├── WavefrontObjVBO (VBO-optimized renderer)
        └── WavefrontObjDisplayList (Display list renderer)
```

### Supporting Classes

- **S_GroupObject**: Represents a named group/object in the OBJ file
- **S_Face**: Represents individual faces with vertex, normal, and UV data
- **ResourceManager**: Central registry for all loaded models

---

## Advantages Over Default System

### 1. **Named Part Rendering**
Unlike the default system, HBM's renderer allows selective rendering of model parts by name:
```java
model.renderPart("wheel");           // Render only the wheel
model.renderOnly("arm", "leg");      // Render multiple parts
model.renderAllExcept("shadow");     // Render everything except shadow
```

### 2. **Performance Optimizations**
- **VBO Support**: Hardware-accelerated vertex buffer objects for faster rendering
- **Display Lists**: Pre-compiled rendering commands for repeated draws
- **Smart Caching**: Models are loaded once and reused

### 3. **Enhanced OBJ Support**
Supports all standard OBJ face formats:
- `f v1 v2 v3` (vertex only)
- `f v1/vt1 v2/vt2 v3/vt3` (vertex + texture coords)
- `f v1//vn1 v2//vn2 v3//vn3` (vertex + normals)
- `f v1/vt1/vn1 v2/vt2/vn2 v3/vt3/vn3` (full format)

### 4. **Flexible Smoothing**
Control smooth shading per model:
```java
new HFRWavefrontObject(resource, false); // Disable smoothing for blocky models
```

### 5. **Tessellator Integration**
Direct access to Minecraft's Tessellator for custom rendering:
```java
Tessellator tess = Tessellator.instance;
tess.startDrawing(GL11.GL_TRIANGLES);
model.tessellateAll(tess);
tess.draw();
```

### 6. **Part Introspection**
Query available model parts at runtime:
```java
List<String> parts = model.getPartNames();
```

---

## Core Components

### HFRWavefrontObject

The main OBJ loader. Parses `.obj` files and creates renderable geometry.

**Constructor Options:**
```java
// Basic loading
HFRWavefrontObject(ResourceLocation resource)

// With smoothing control
HFRWavefrontObject(ResourceLocation resource, boolean smoothing)

// From stream (advanced)
HFRWavefrontObject(String filename, InputStream inputStream)
```

**Conversion Methods:**
```java
model.asVBO()          // Convert to VBO renderer (fastest)
model.asDisplayList()  // Convert to display list renderer (good balance)
// Keep as base (most flexible, slower)
```

### WavefrontObjVBO

Hardware-accelerated VBO renderer. Best for static models rendered many times.

**Features:**
- OpenGL 1.5+ Vertex Buffer Objects
- Separate buffers for vertices, UVs, and normals
- Extremely fast for repeated rendering
- Higher memory usage upfront

**When to Use:**
- Static machine models
- Models rendered every frame
- High-performance requirements

### WavefrontObjDisplayList

OpenGL display list renderer. Good balance between speed and flexibility.

**Features:**
- Pre-compiled rendering commands
- Fast repeated rendering
- Lower memory overhead than VBOs
- OpenGL 1.1+ compatible

**When to Use:**
- Models with occasional updates
- Medium complexity models
- Balance between speed and memory

---

## Model Format Support

### Supported Geometry

| Feature | Supported | Notes |
|---------|-----------|-------|
| **Triangles** | ✅ Yes | `f v1 v2 v3` |
| **Quads** | ✅ Yes | `f v1 v2 v3 v4` |
| **N-gons** | ❌ No | Use triangulation |
| **Vertices (v)** | ✅ Yes | 3D coordinates |
| **Normals (vn)** | ✅ Yes | Per-vertex or face normals |
| **UVs (vt)** | ✅ Yes | 2D and 3D texture coordinates |
| **Groups (g)** | ✅ Yes | Named parts |
| **Objects (o)** | ✅ Yes | Treated same as groups |
| **Materials (mtl)** | ❌ No | Use Minecraft textures instead |
| **Smooth Shading (s)** | ✅ Partial | Global setting, not per-face |

### Face Format Support

All standard OBJ face formats are supported:

```obj
# Vertex only
f 1 2 3

# Vertex + Texture
f 1/1 2/2 3/3

# Vertex + Normal (no texture)
f 1//1 2//2 3//3

# Full format (vertex/texture/normal)
f 1/1/1 2/2/2 3/3/3
```

### Drawing Modes

The system automatically detects the appropriate OpenGL drawing mode:
- **Triangles**: GL_TRIANGLES (3 vertices per face)
- **Quads**: GL_QUADS (4 vertices per face)

**Note:** All faces in a single group must use the same vertex count. Mix triangles and quads by using separate groups.

---

## How to Use

### Step 1: Create Your OBJ Model

**Blender Export Settings:**
1. File → Export → Wavefront (.obj)
2. Enable:
   - ✅ Write Normals
   - ✅ Include UVs
   - ✅ Triangulate Faces (recommended)
   - ✅ Write Materials (optional, ignored by renderer)
3. Forward: -Z Forward
4. Up: Y Up
5. Apply Modifiers: Yes

**Naming Groups:**
Use meaningful names in your 3D software:
```obj
g body
v 0.0 0.0 0.0
# ... vertices

g door
v 1.0 0.0 0.0
# ... vertices
```

### Step 2: Add Model to ResourceManager

**Location:** `src/main/java/com/hbm/main/ResourceManager.java`

```java
public class ResourceManager {

    // Basic model (no optimization)
    public static final IModelCustom my_machine =
        new HFRWavefrontObject(new ResourceLocation(RefStrings.MODID,
            "models/machines/my_machine.obj"));

    // VBO optimized (recommended for static models)
    public static final IModelCustom my_turret =
        new HFRWavefrontObject(new ResourceLocation(RefStrings.MODID,
            "models/turrets/my_turret.obj")).asVBO();

    // Without smoothing (for blocky/pixelated models)
    public static final IModelCustom my_computer =
        new HFRWavefrontObject(new ResourceLocation(RefStrings.MODID,
            "models/machines/my_computer.obj"), false).asVBO();

    // Display list (good balance)
    public static final IModelCustom my_weapon =
        new HFRWavefrontObject(new ResourceLocation(RefStrings.MODID,
            "models/weapons/my_weapon.obj")).asDisplayList();
}
```

### Step 3: Create Tile Entity Renderer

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

    // Texture location
    private static final ResourceLocation TEX =
        new ResourceLocation(RefStrings.MODID, "textures/models/machines/my_machine.png");

    @Override
    public void renderTileEntityAt(TileEntity tileEntity, double x, double y, double z, float partialTicks) {
        if(!(tileEntity instanceof TileEntityMyMachine)) return;
        TileEntityMyMachine machine = (TileEntityMyMachine) tileEntity;

        // Get block metadata for rotation
        int meta = tileEntity.getBlockMetadata();

        GL11.glPushMatrix();

        // Position the model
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

        // Enable/disable GL states as needed
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_BLEND);

        // Render the model
        ResourceManager.my_machine.renderAll();

        GL11.glPopMatrix();
    }

    @Override
    public Item getItemForRenderer() {
        return Item.getItemFromBlock(ModBlocks.my_machine);
    }

    @Override
    public IItemRenderer getRenderer() {
        return new ItemRenderBase() {
            @Override
            public void renderInventory() {
                // Position for inventory rendering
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

### Step 4: Register Renderer

**In your ClientProxy:**
```java
public class ClientProxy extends CommonProxy {

    @Override
    public void registerRenderInfo() {
        // Tile entity renderer
        ClientRegistry.bindTileEntitySpecialRenderer(
            TileEntityMyMachine.class,
            new RenderMyMachine()
        );

        // Item renderer (if using IItemRendererProvider)
        RenderingRegistry.registerBlockHandler(
            new BlockRenderHandler()
        );
    }
}
```

---

## Rendering Methods

### Basic Rendering

```java
// Render entire model
model.renderAll();

// Get model type
String type = model.getType(); // Returns "obj", "obj_vbo", or "obj_list"
```

### Selective Rendering

```java
// Render specific part
model.renderPart("door");

// Render multiple parts
model.renderOnly("wheel_fl", "wheel_fr", "wheel_rl", "wheel_rr");

// Render everything except certain parts
model.renderAllExcept("glass", "lights");
```

### Advanced: Tessellator Rendering

For custom rendering effects or batching:

```java
Tessellator tess = Tessellator.instance;
tess.startDrawing(GL11.GL_TRIANGLES);

// Set color tint
tess.setColorRGBA(255, 0, 0, 255); // Red tint

// Render model into tessellator
model.tessellateAll(tess);

// Or render specific parts
model.tessellatePart(tess, "body");
model.tessellateOnly(tess, "part1", "part2");
model.tessellateAllExcept(tess, "shadow");

tess.draw();
```

### Animated Parts

```java
@Override
public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
    TileEntityMyMachine machine = (TileEntityMyMachine) te;

    GL11.glPushMatrix();
    GL11.glTranslated(x + 0.5, y, z + 0.5);

    bindTexture(TEX);

    // Render static base
    ResourceManager.my_machine.renderAllExcept("door", "arm");

    // Animate door (opens based on progress)
    GL11.glPushMatrix();
    GL11.glTranslatef(1.0F, 0.0F, 0.0F); // Door hinge position
    GL11.glRotatef(machine.getDoorAngle(), 0, 1, 0); // Rotate around Y
    GL11.glTranslatef(-1.0F, 0.0F, 0.0F); // Move back
    ResourceManager.my_machine.renderPart("door");
    GL11.glPopMatrix();

    // Animate arm (rotates continuously)
    GL11.glPushMatrix();
    GL11.glTranslatef(0.0F, 1.5F, 0.0F);
    GL11.glRotatef(machine.getArmRotation(), 0, 1, 0);
    GL11.glTranslatef(0.0F, -1.5F, 0.0F);
    ResourceManager.my_machine.renderPart("arm");
    GL11.glPopMatrix();

    GL11.glPopMatrix();
}
```

### Multi-State Rendering

```java
// Render different models based on state
if(machine.hasItems()) {
    ResourceManager.incubator_full.renderAll();
} else {
    ResourceManager.incubator_empty.renderAll();
}

// Or render different parts based on state
ResourceManager.machine.renderPart("base");
if(machine.isPowered()) {
    ResourceManager.machine.renderPart("lights_on");
} else {
    ResourceManager.machine.renderPart("lights_off");
}
```

---

## Performance Optimizations

### Choosing the Right Renderer

| Use Case | Renderer Type | Reason |
|----------|--------------|--------|
| Static machine blocks | `.asVBO()` | Rendered every frame, benefit from GPU |
| Animated entities | Base object | Need flexible per-frame changes |
| Item rendering | `.asDisplayList()` | Balance between speed and memory |
| GUI models | `.asDisplayList()` | Good for occasional rendering |
| Particle effects | Base object | Too transient for optimization |

### Performance Tips

1. **Use VBOs for static geometry**
   ```java
   public static final IModelCustom turret = obj.asVBO();
   ```

2. **Batch similar renders**
   ```java
   bindTexture(TEX);
   GL11.glEnable(GL11.GL_CULL_FACE);
   model1.renderAll();
   model2.renderAll();
   model3.renderAll();
   // Don't rebind texture/state between each
   ```

3. **Minimize GL state changes**
   ```java
   // Good: Set state once
   GL11.glEnable(GL11.GL_BLEND);
   renderManyModels();
   GL11.glDisable(GL11.GL_BLEND);

   // Bad: Toggle state repeatedly
   for(Model m : models) {
       GL11.glEnable(GL11.GL_BLEND);
       m.render();
       GL11.glDisable(GL11.GL_BLEND);
   }
   ```

4. **Disable smoothing for simple models**
   ```java
   new HFRWavefrontObject(resource, false); // Faster normal calculation
   ```

5. **Use frustum culling**
   ```java
   if(!isInRenderDistance(te)) return;
   // Don't render if too far away
   ```

### Memory Considerations

- **Base HFRWavefrontObject**: ~100KB per model
- **VBO**: +50% memory (stores GPU buffers)
- **Display List**: +20% memory (stores compiled commands)

Choose based on your needs:
- Hundreds of different models? Use base
- Same model rendered many times? Use VBO
- Medium complexity? Use display list

---

## Best Practices

### Model Creation

1. **Use consistent scale**: 1 Minecraft block = 1 unit in Blender
2. **Center your model**: Origin at (0, 0, 0) for easier transforms
3. **Name groups descriptively**: `body`, `door_left`, `wheel_front_right`
4. **Triangulate before export**: Prevents rendering issues
5. **Keep poly count reasonable**: <5000 tris for machines, <1000 for items

### Texture Mapping

1. **Use power-of-2 textures**: 512x512, 1024x1024, etc.
2. **Single texture per model**: Easier management, better performance
3. **UV unwrap carefully**: Avoid stretching
4. **Test in-game early**: UV issues are easier to fix early

### Code Organization

1. **Register models in ResourceManager**: Central location
2. **Use constants for texture locations**: Easy to update
3. **Separate renderer classes**: One per tile entity type
4. **Comment complex transforms**: Helps others understand rotations

### Debugging

1. **Check console for model errors**: Parse errors show line numbers
2. **Verify face format consistency**: All tris or all quads per group
3. **Test without textures first**: Use solid colors to verify geometry
4. **Use F3 + B**: Shows hitboxes in-game

---

## Examples

### Example 1: Simple Static Machine

```java
// ResourceManager.java
public static final IModelCustom simple_furnace =
    new HFRWavefrontObject(new ResourceLocation(RefStrings.MODID,
        "models/machines/simple_furnace.obj")).asVBO();

// RenderSimpleFurnace.java
public class RenderSimpleFurnace extends TileEntitySpecialRenderer {
    private static final ResourceLocation TEX =
        new ResourceLocation(RefStrings.MODID, "textures/models/machines/simple_furnace.png");

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float f) {
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y, z + 0.5);

        // Simple rotation based on metadata
        GL11.glRotatef(te.getBlockMetadata() * 90, 0, 1, 0);

        bindTexture(TEX);
        ResourceManager.simple_furnace.renderAll();

        GL11.glPopMatrix();
    }
}
```

### Example 2: Machine with Animated Parts

```java
// Model has groups: "base", "door", "spinner"
public class RenderAnimatedMachine extends TileEntitySpecialRenderer {
    private static final ResourceLocation TEX =
        new ResourceLocation(RefStrings.MODID, "textures/models/machines/animated.png");

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        TileEntityAnimated machine = (TileEntityAnimated) te;

        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y, z + 0.5);
        bindTexture(TEX);

        // Render static base
        ResourceManager.animated_machine.renderPart("base");

        // Animated door
        GL11.glPushMatrix();
        float doorAngle = machine.getDoorAngle() + partialTicks * machine.getDoorSpeed();
        GL11.glTranslatef(-0.5F, 0, 0); // Door hinge
        GL11.glRotatef(doorAngle, 0, 1, 0);
        GL11.glTranslatef(0.5F, 0, 0);
        ResourceManager.animated_machine.renderPart("door");
        GL11.glPopMatrix();

        // Spinning part
        GL11.glPushMatrix();
        float spinAngle = (machine.getSpinTicks() + partialTicks) * 10.0F;
        GL11.glTranslatef(0, 0.5F, 0); // Spinner center
        GL11.glRotatef(spinAngle, 0, 1, 0);
        GL11.glTranslatef(0, -0.5F, 0);
        ResourceManager.animated_machine.renderPart("spinner");
        GL11.glPopMatrix();

        GL11.glPopMatrix();
    }
}
```

### Example 3: Multi-State Machine

```java
// Multiple model variants
public static final IModelCustom incubator_empty =
    new HFRWavefrontObject(new ResourceLocation(RefStrings.MODID,
        "models/machines/incubator_empty.obj")).asVBO();
public static final IModelCustom incubator_full =
    new HFRWavefrontObject(new ResourceLocation(RefStrings.MODID,
        "models/machines/incubator_full.obj")).asVBO();

// Renderer switches between them
public class RenderIncubator extends TileEntitySpecialRenderer {
    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float f) {
        TileEntityIncubator incubator = (TileEntityIncubator) te;

        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y, z + 0.5);
        bindTexture(TEX);

        // Choose model based on state
        if(incubator.hasItems()) {
            ResourceManager.incubator_full.renderAll();
        } else {
            ResourceManager.incubator_empty.renderAll();
        }

        GL11.glPopMatrix();
    }
}
```

### Example 4: Item with Dynamic Parts

```java
// Weapon with magazine that can be rendered separately
public class ItemRenderMyGun extends ItemRenderWeaponBase {
    @Override
    public void setupFirstPerson() {
        GL11.glTranslated(0, -0.2, 0.5);
        GL11.glScaled(0.5, 0.5, 0.5);
    }

    @Override
    public void renderFirstPerson() {
        bindTexture(TEX);

        // Render gun body
        ResourceManager.my_gun.renderAllExcept("magazine");

        // Only render magazine if loaded
        ItemStack stack = Minecraft.getMinecraft().thePlayer.getHeldItem();
        if(stack != null && hasAmmo(stack)) {
            ResourceManager.my_gun.renderPart("magazine");
        }
    }
}
```

### Example 5: Glowing Parts

```java
// Model with separate glowing elements
@Override
public void renderTileEntityAt(TileEntity te, double x, double y, double z, float f) {
    TileEntityPowered machine = (TileEntityPowered) te;

    GL11.glPushMatrix();
    GL11.glTranslated(x + 0.5, y, z + 0.5);

    // Render main body
    bindTexture(TEX);
    ResourceManager.powered_machine.renderAllExcept("lights");

    // Render glowing lights if powered
    if(machine.isPowered()) {
        GL11.glDisable(GL11.GL_LIGHTING); // Make it glow
        GL11.glDisable(GL11.GL_CULL_FACE);

        bindTexture(TEX_LIGHTS);
        ResourceManager.powered_machine.renderPart("lights");

        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_CULL_FACE);
    }

    GL11.glPopMatrix();
}
```

---

## Troubleshooting

### Common Issues

**Model doesn't appear:**
- Check console for parse errors
- Verify texture path is correct
- Ensure model is registered in ResourceManager
- Check GL state (culling, depth test)

**Wrong rotation/position:**
- Verify pivot point in 3D software
- Check GL transform order (translate then rotate)
- Test with identity transforms first

**Texture stretched/wrong:**
- Re-export OBJ with UVs enabled
- Verify UV unwrap in 3D software
- Check texture is power-of-2 dimensions

**Performance issues:**
- Use `.asVBO()` for frequently rendered models
- Reduce polygon count
- Batch texture binds
- Use frustum culling

**Z-fighting:**
- Separate overlapping faces slightly
- Use GL depth offset: `GL11.glPolygonOffset(-1, -1)`
- Ensure normals face correct direction

---

## Conclusion

The HBM Model Renderer System provides a powerful, flexible, and performant way to render complex 3D models in Minecraft 1.7.10. By understanding the architecture and following best practices, you can create visually impressive machines, weapons, and entities with ease.

**Key Takeaways:**
- Use VBOs for static models rendered frequently
- Leverage named parts for animations and multi-state models
- Optimize by batching and minimizing GL state changes
- Export models properly from your 3D software
- Test early and often in-game

For more examples, browse the existing renderers in `com.hbm.render.tileentity` and `com.hbm.render.item`.

---

**Document Version:** 1.0
**Last Updated:** January 2026
**Maintained By:** HBM Development Team

