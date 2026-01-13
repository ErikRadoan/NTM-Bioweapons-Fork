package com.hbm.tileentity.machine;

import com.hbm.blocks.ModBlocks;
import com.hbm.inventory.container.ContainerDecoComputer;
import com.hbm.inventory.gui.GUIDecoComputer;
import com.hbm.tileentity.IGUIProvider;
import com.hbm.tileentity.TileEntityMachineBase;
import com.hbm.extprop.pathogen.Pathogen;
import com.hbm.extprop.pathogen.PathogenRegistry;
import com.hbm.items.special.ItemBloodVial;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.Set;

public class TileEntityDecoComputer extends TileEntityMachineBase implements IGUIProvider {

    private List<ChunkCoordinates> serverRacks = new ArrayList<ChunkCoordinates>();
    private int computePower = 0;

    public long power = 0;
    public static final long maxPower = 100000;
    public int progress = 0;
    public int progressTime = 120000; // 100 minutes in ticks (100 * 60 * 20)

    // New fields for dynamic processing
    public int connectedRacks = 0;
    public int totalComputeUnits = 0;
    public int utilizedComputeUnits = 0;
    public static final long POWER_PER_UNIT_PER_TICK = 250; // 5000 HE/s = 250 HE/tick (at 20 ticks/sec)

    // Console system
    public List<String> consoleLines = new ArrayList<String>();
    public String currentCommand = "";

    // Analysis state
    public boolean isAnalyzing = false;
    public String analyzingType = "";
    public int analysisTicks = 0;

    // Naming prompt state (after successful analysis)
    public boolean awaitingName = false;
    public NBTTagCompound pendingPathogenData = null;

    private static final String[] ANALYSIS_MESSAGES = {
        "Initializing sequencer...",
        "Reading DNA strands...",
        "Analyzing protein structures...",
        "Detecting mutations...",
        "Cross-referencing database...",
        "Computing virulence factors...",
        "Finalizing report..."
    };

    public TileEntityDecoComputer() {
        super(2); // 2 slots: input and output
        consoleLines.add("HPC Terminal v2.1");
        consoleLines.add("Type 'help' for commands");
        consoleLines.add("");
    }

    @Override
    public String getName() {
        return "container.decoComputer";
    }

    public long getMaxPower() {
        return maxPower;
    }

    public int getProgressTime() {
        return progressTime;
    }

    public long getPower() {
        return power;
    }

    public int getProgress() {
        return progress;
    }

    public int getConnectedRacks() {
        return connectedRacks;
    }

    public int getTotalComputeUnits() {
        return totalComputeUnits;
    }

    public int getUtilizedComputeUnits() {
        return utilizedComputeUnits;
    }

    /**
     * Calculate processing time based on utilized compute units
     * 1 unit = 100 minutes (120000 ticks)
     * 10 units = 5 minutes (6000 ticks)
     * Non-linear approach to 0
     */
    private void calculateProcessingTime() {
        if(utilizedComputeUnits <= 0) {
            progressTime = 120000; // Default 100 minutes
        } else {
            // Non-linear formula: time = 120000 / (1 + log10(units) * 9)
            // At 1 unit: 120000 / 1 = 120000 ticks (100 min)
            // At 10 units: 120000 / 10 = 12000 ticks (10 min) - adjusted to approach target
            double factor = 1.0 + (Math.log10(utilizedComputeUnits) / Math.log10(10)) * 19.0;
            progressTime = (int)(120000 / factor);
            if(progressTime < 100) progressTime = 100; // Minimum 5 seconds
        }
    }

    /**
     * Scans for connected server racks using BFS (Breadth-First Search)
     * and registers this PC as their access unit
     */
    public void scanAndRegisterServerRacks() {
        System.out.println("[DEBUG] scanAndRegisterServerRacks called at " + xCoord + "," + yCoord + "," + zCoord);
        // Clear existing connections
        clearAllConnections();
        serverRacks.clear();

        Set<ChunkCoordinates> visited = new HashSet<ChunkCoordinates>();
        Queue<ChunkCoordinates> queue = new LinkedList<ChunkCoordinates>();
        int[][] offsets = {{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};

        // Check all 6 neighboring blocks of the PC
        for(int[] off : offsets) {
            int nx = xCoord + off[0];
            int ny = yCoord + off[1];
            int nz = zCoord + off[2];

            if(worldObj.getBlock(nx, ny, nz) == ModBlocks.server_rack) {
                ChunkCoordinates c = new ChunkCoordinates(nx, ny, nz);
                queue.add(c);
                visited.add(c);
            }
        }

        // BFS to find all connected racks
        while(!queue.isEmpty()) {
            ChunkCoordinates cur = queue.poll();
            TileEntity te = worldObj.getTileEntity(cur.posX, cur.posY, cur.posZ);

            if(!(te instanceof TileEntityServerRack)) continue;
            TileEntityServerRack rack = (TileEntityServerRack) te;

            // Only connect if rack doesn't have an access unit yet
            if(rack.accessUnit == null) {
                rack.setAccessUnit(new ChunkCoordinates(xCoord, yCoord, zCoord));
                serverRacks.add(cur);
                rack.markDirty();

                // Check all neighbors of this rack
                for(int[] off : offsets) {
                    int nx = cur.posX + off[0];
                    int ny = cur.posY + off[1];
                    int nz = cur.posZ + off[2];

                    if(worldObj.getBlock(nx, ny, nz) == ModBlocks.server_rack) {
                        ChunkCoordinates n = new ChunkCoordinates(nx, ny, nz);
                        if(!visited.contains(n)) {
                            visited.add(n);
                            queue.add(n);
                        }
                    }
                }
            }
        }

        // Calculate initial compute power
        updateComputePower();
    }

    /**
     * Clears all server rack connections
     */
    private void clearAllConnections() {
        for(ChunkCoordinates coord : serverRacks) {
            TileEntity te = worldObj.getTileEntity(coord.posX, coord.posY, coord.posZ);
            if(te instanceof TileEntityServerRack) {
                ((TileEntityServerRack) te).setAccessUnit(null);
            }
        }
    }

    /**
     * Updates the total compute power from all connected racks
     * This method is called when the computer is clicked
     */
    public void updateComputePower() {
        System.out.println("[DEBUG] updateComputePower called. Current racks: " + serverRacks.size());
        computePower = 0;
        List<ChunkCoordinates> remove = new ArrayList<ChunkCoordinates>();

        for(ChunkCoordinates coord : serverRacks) {
            TileEntity te = worldObj.getTileEntity(coord.posX, coord.posY, coord.posZ);
            if(te instanceof TileEntityServerRack) {
                TileEntityServerRack rack = (TileEntityServerRack) te;
                // Verify this rack is still connected to us
                if(rack.accessUnit != null && rack.accessUnit.posX == xCoord && rack.accessUnit.posY == yCoord && rack.accessUnit.posZ == zCoord) {
                    // Try to consume power for each compute unit
                    int poweredUnits = rack.consumePowerForCompute(rack.compute_unit_number);
                    computePower += poweredUnits;
                    System.out.println("[DEBUG] Rack at " + coord.posX + "," + coord.posY + "," + coord.posZ +
                                     " has " + rack.compute_unit_number + " units, powered " + poweredUnits +
                                     " (had " + (rack.power + poweredUnits * TileEntityServerRack.POWER_PER_UNIT) + " HE, now " + rack.power + " HE)");
                } else {
                    remove.add(coord);
                }
            } else {
                remove.add(coord);
            }
        }

        // Remove invalid racks
        serverRacks.removeAll(remove);
        this.markDirty();
        System.out.println("[DEBUG] Final compute power: " + computePower);
    }

    /**
     * Returns the current compute power
     */
    public int getComputePower() {
        return computePower;
    }

    @Override
    public void updateEntity() {
        if(!worldObj.isRemote) {
            // Count connected racks and total compute units
            connectedRacks = 0;
            totalComputeUnits = 0;
            utilizedComputeUnits = 0;

            for(ChunkCoordinates coord : serverRacks) {
                TileEntity te = worldObj.getTileEntity(coord.posX, coord.posY, coord.posZ);
                if(te instanceof TileEntityServerRack) {
                    TileEntityServerRack rack = (TileEntityServerRack) te;
                    connectedRacks++;
                    totalComputeUnits += rack.compute_unit_number;
                }
            }

            // Process if input slot has item or if analyzing
            if(slots[0] != null || isAnalyzing) {
                // Try to draw power from each rack and count utilized units
                for(ChunkCoordinates coord : serverRacks) {
                    TileEntity te = worldObj.getTileEntity(coord.posX, coord.posY, coord.posZ);
                    if(te instanceof TileEntityServerRack) {
                        TileEntityServerRack rack = (TileEntityServerRack) te;

                        // Calculate power needed for this rack's units this tick
                        long powerNeeded = rack.compute_unit_number * POWER_PER_UNIT_PER_TICK;

                        // Check if rack has enough power
                        if(rack.getPower() >= powerNeeded) {
                            // Draw power
                            rack.setPower(rack.getPower() - powerNeeded);
                            rack.markDirty();

                            // Count these units as utilized
                            utilizedComputeUnits += rack.compute_unit_number;
                        }
                    }
                }

                // Calculate processing time based on utilized units
                calculateProcessingTime();

                // Increment progress
                progress++;

                // Update analysis if active
                if(isAnalyzing) {
                    updateAnalysis();
                } else if(progress >= progressTime) {
                    progress = 0;
                    // Process the blood vial (old system, kept for compatibility)
                    processBloodVial();
                }
            } else {
                progress = 0;
                // Still calculate time even without item for display
                calculateProcessingTime();
            }

            this.networkPackNT(25);
        }
    }

    /**
     * Process blood vial and create a compact disc with pathogen analysis
     */
    private void processBloodVial() {
        if(slots[0] == null) return;

        // Create compact disc output with pathogen info
        ItemStack output = new ItemStack(com.hbm.items.ModItems.compact_disc, 1, 0);

        // Copy pathogen data from input
        if(slots[0].hasTagCompound() && slots[0].stackTagCompound.hasKey("PathogenId")) {
            String pathogenId = slots[0].stackTagCompound.getString("PathogenId");

            // Create NBT data for the compact disc
            if(output.stackTagCompound == null) {
                output.stackTagCompound = new NBTTagCompound();
            }

            // Copy pathogen ID and data
            output.stackTagCompound.setString("PathogenId", pathogenId);

            // Copy full pathogen data including properties
            if(slots[0].stackTagCompound.hasKey("pathogen_0")) {
                NBTTagCompound pathogenData = slots[0].stackTagCompound.getCompoundTag("pathogen_0");
                output.stackTagCompound.setTag("pathogen_0", pathogenData.copy());
            }
        }

        // Try to output
        if(slots[1] == null) {
            slots[1] = output;
            slots[0] = null;
        } else if(slots[1].isItemEqual(output) && ItemStack.areItemStackTagsEqual(slots[1], output)) {
            if(slots[1].stackSize < slots[1].getMaxStackSize()) {
                slots[1].stackSize++;
                slots[0] = null;
            }
        }

        markDirty();
    }

    /**
     * Execute console command
     */
    public void executeCommand(String cmd) {
        cmd = cmd.trim();
        if(cmd.isEmpty()) return;

        // Add command to console
        consoleLines.add("> " + cmd);

        // Handle naming prompt state
        if(awaitingName) {
            handleNamingInput(cmd);
            return;
        }

        String[] parts = cmd.split(" ");
        String command = parts[0].toLowerCase();

        if(command.equals("help")) {
            consoleLines.add("Available commands:");
            consoleLines.add("  help - Show this message");
            consoleLines.add("  info - System information");
            consoleLines.add("  analyze <type> - Analyze sample");
            consoleLines.add("    Types: virus, bacteria,");
            consoleLines.add("           fungus, prion, parasite");
            consoleLines.add("  display - Show disc pathogen info");
            consoleLines.add("  wipe - Wipe disc contents");
            consoleLines.add("  clear - Clear console");
        } else if(command.equals("info")) {
            consoleLines.add("=== System Info ===");
            consoleLines.add("Connected Racks: " + connectedRacks);
            consoleLines.add("Total Compute: " + totalComputeUnits + " units");
            consoleLines.add("Active Compute: " + utilizedComputeUnits + " units");
            consoleLines.add("Processing Time: " + (progressTime / 20) + "s");
        } else if(command.equals("analyze")) {
            if(parts.length < 2) {
                consoleLines.add("ERROR: Specify pathogen type");
                consoleLines.add("Usage: analyze <type>");
            } else if(isAnalyzing) {
                consoleLines.add("ERROR: Analysis in progress");
            } else if(slots[0] == null) {
                consoleLines.add("ERROR: No sample in slot 1");
            } else if(slots[0].getItem() != com.hbm.items.ModItems.sample_full) {
                consoleLines.add("ERROR: Invalid sample");
            } else if(ItemBloodVial.getState(slots[0]) != ItemBloodVial.SampleState.INFECTED) {
                consoleLines.add("ERROR: Sample not infected");
            } else {
                // Start analysis
                analyzingType = parts[1].toUpperCase();
                isAnalyzing = true;
                progress = 0;
                analysisTicks = 0;
                consoleLines.add("Starting analysis...");
                consoleLines.add("Target type: " + analyzingType);
            }
        } else if(command.equals("display")) {
            displayDiscInfo();
        } else if(command.equals("wipe")) {
            wipeDisc();
        } else if(command.equals("clear")) {
            consoleLines.clear();
        } else {
            consoleLines.add("ERROR: Unknown command");
            consoleLines.add("Type 'help' for commands");
        }

        consoleLines.add("");

        // Keep only last 50 lines
        while(consoleLines.size() > 50) {
            consoleLines.remove(0);
        }

        this.markDirty();
    }

    /**
     * Handle naming input after successful analysis
     */
    private void handleNamingInput(String name) {
        if(slots[1] == null || slots[1].getItem() != com.hbm.items.ModItems.compact_disc) {
            consoleLines.add("ERROR: Disc removed!");
            awaitingName = false;
            pendingPathogenData = null;
            return;
        }

        // Write data to disc with name
        if(slots[1].stackTagCompound == null) {
            slots[1].stackTagCompound = new NBTTagCompound();
        }

        // Copy pathogen data from sample
        if(pendingPathogenData != null) {
            for(Object key : pendingPathogenData.func_150296_c()) {
                String keyStr = (String) key;
                slots[1].stackTagCompound.setTag(keyStr, pendingPathogenData.getTag(keyStr).copy());
            }
        }

        // Set the disc name
        slots[1].stackTagCompound.setString("DiscName", name);

        consoleLines.add("Disc named: " + name);
        consoleLines.add("SUCCESS: Data written to disc");
        consoleLines.add("");

        awaitingName = false;
        pendingPathogenData = null;

        this.markDirty();
    }

    /**
     * Display pathogen info from disc
     */
    private void displayDiscInfo() {
        if(slots[1] == null) {
            consoleLines.add("ERROR: No disc in slot 2");
            return;
        }

        if(slots[1].getItem() != com.hbm.items.ModItems.compact_disc) {
            consoleLines.add("ERROR: Slot 2 is not a disc");
            return;
        }

        if(!slots[1].hasTagCompound()) {
            consoleLines.add("ERROR: Disc is empty");
            return;
        }

        NBTTagCompound nbt = slots[1].stackTagCompound;

        // Get pathogen ID from either location
        String pathogenId = null;
        if(nbt.hasKey("PathogenId")) {
            pathogenId = nbt.getString("PathogenId");
        } else if(nbt.hasKey("pathogen_0")) {
            NBTTagCompound pathogenData = nbt.getCompoundTag("pathogen_0");
            if(pathogenData.hasKey("id")) {
                pathogenId = pathogenData.getString("id");
            }
        }

        if(pathogenId == null || pathogenId.isEmpty()) {
            consoleLines.add("ERROR: Disc has no pathogen data");
            return;
        }

        String discName = nbt.hasKey("DiscName") ? nbt.getString("DiscName") : "Unnamed";

        consoleLines.add("=== Disc Contents ===");
        consoleLines.add("Name: " + discName);
        consoleLines.add("");

        // Create pathogen instance to display info
        Pathogen pathogen = PathogenRegistry.createPathogen(pathogenId);
        if(pathogen != null) {
            // Load saved data if present
            if(nbt.hasKey("pathogen_0")) {
                NBTTagCompound pathogenData = nbt.getCompoundTag("pathogen_0");
                if(pathogenData.hasKey("data")) {
                    pathogen.setData(com.hbm.extprop.pathogen.PathogenData.load(pathogenData.getCompoundTag("data")));
                }
            }

            consoleLines.add("Pathogen ID: " + pathogenId);
            consoleLines.add("Type: " + pathogen.getMicrobialType().name());
            consoleLines.add("Biosafety Level: " + pathogen.getBiosaftyLevel());
            consoleLines.add("");

            // Display component info
            consoleLines.add("--- Components ---");
            for(com.hbm.extprop.pathogen.component.PathogenComponent comp : pathogen.getData().getAllComponents()) {
                String compInfo = comp.getKey();

                // Add extra info for specific components
                if(comp instanceof com.hbm.extprop.pathogen.component.IncubationComponent) {
                    com.hbm.extprop.pathogen.component.IncubationComponent inc =
                        (com.hbm.extprop.pathogen.component.IncubationComponent) comp;
                    compInfo += " (" + (inc.getIncubationTime() / 20) + "s)";
                } else if(comp instanceof com.hbm.extprop.pathogen.component.AirborneComponent) {
                    com.hbm.extprop.pathogen.component.AirborneComponent air =
                        (com.hbm.extprop.pathogen.component.AirborneComponent) comp;
                    compInfo += " (rate: " + String.format("%.1f", air.getAirborneRate()) + ")";
                } else if(comp instanceof com.hbm.extprop.pathogen.component.TransmissibilityComponent) {
                    com.hbm.extprop.pathogen.component.TransmissibilityComponent trans =
                        (com.hbm.extprop.pathogen.component.TransmissibilityComponent) comp;
                    compInfo += " (" + String.format("%.1f", trans.getTransmissibility()) + "%)";
                } else if(comp instanceof com.hbm.extprop.pathogen.component.ISymptom) {
                    com.hbm.extprop.pathogen.component.ISymptom symptom =
                        (com.hbm.extprop.pathogen.component.ISymptom) comp;
                    compInfo += " (start: " + (symptom.getStartTime() / 20) + "s)";
                }

                consoleLines.add("  " + compInfo);
            }
        } else {
            consoleLines.add("ERROR: Unknown pathogen type");
        }

        consoleLines.add("");

        // Keep console manageable
        while(consoleLines.size() > 100) {
            consoleLines.remove(0);
        }

        this.markDirty();
    }

    /**
     * Wipe disc contents
     */
    private void wipeDisc() {
        if(slots[1] == null) {
            consoleLines.add("ERROR: No disc in slot 2");
            return;
        }

        if(slots[1].getItem() != com.hbm.items.ModItems.compact_disc) {
            consoleLines.add("ERROR: Slot 2 is not a disc");
            return;
        }

        if(!slots[1].hasTagCompound() || slots[1].stackTagCompound.hasNoTags()) {
            consoleLines.add("Disc is already empty");
            return;
        }

        // Clear all NBT data
        slots[1].stackTagCompound = null;

        consoleLines.add("Disc wiped successfully");

        this.markDirty();
    }

    /**
     * Update analysis progress
     */
    private void updateAnalysis() {
        if(!isAnalyzing) return;

        // Show periodic messages
        int messageInterval = progressTime / ANALYSIS_MESSAGES.length;
        if(progress % messageInterval == 0 && progress > 0) {
            int messageIndex = Math.min(progress / messageInterval, ANALYSIS_MESSAGES.length - 1);
            consoleLines.add(ANALYSIS_MESSAGES[messageIndex]);

            // Show progress percentage
            int percent = (int)((progress * 100.0) / progressTime);
            consoleLines.add("Progress: " + percent + "%");
            consoleLines.add("");

            // Keep console manageable
            while(consoleLines.size() > 50) {
                consoleLines.remove(0);
            }
        }

        analysisTicks++;

        // Check if analysis complete
        if(progress >= progressTime) {
            completeAnalysis();
        }
    }

    /**
     * Complete analysis and check result
     */
    private void completeAnalysis() {
        if(slots[0] == null) {
            consoleLines.add("ERROR: Sample removed!");
            isAnalyzing = false;
            progress = 0;
            return;
        }

        // Get actual pathogen type - check both locations for compatibility
        String actualType = "UNKNOWN";
        String pathogenId = null;

        if(slots[0].hasTagCompound()) {
            NBTTagCompound nbt = slots[0].stackTagCompound;

            // First try PathogenId at root level
            if(nbt.hasKey("PathogenId")) {
                pathogenId = nbt.getString("PathogenId");
            }
            // Also check pathogen_0 compound (where the data actually is stored)
            else if(nbt.hasKey("pathogen_0")) {
                NBTTagCompound pathogenData = nbt.getCompoundTag("pathogen_0");
                if(pathogenData.hasKey("id")) {
                    pathogenId = pathogenData.getString("id");
                }
            }

            if(pathogenId != null && !pathogenId.isEmpty()) {
                Pathogen pathogen = PathogenRegistry.createPathogen(pathogenId);
                if(pathogen != null) {
                    actualType = pathogen.getMicrobialType().name();
                }
            }
        }

        consoleLines.add("=== Analysis Complete ===");
        consoleLines.add("Detected type: " + actualType);
        consoleLines.add("User input: " + analyzingType);

        // Check if types match
        if(actualType.equalsIgnoreCase(analyzingType)) {
            consoleLines.add("MATCH: Preparing disc...");

            // Check if slot 2 has a disc
            if(slots[1] == null) {
                consoleLines.add("ERROR: No disc in slot 2");
                consoleLines.add("Insert empty Compact Disc");
            } else if(slots[1].getItem() != com.hbm.items.ModItems.compact_disc) {
                consoleLines.add("ERROR: Slot 2 is not a disc");
            } else {
                // Check if disc already has data
                boolean hasData = slots[1].hasTagCompound() &&
                                 (slots[1].stackTagCompound.hasKey("PathogenId") ||
                                  slots[1].stackTagCompound.hasKey("pathogen_0"));

                if(hasData) {
                    consoleLines.add("WARN: Disc has data");
                    consoleLines.add("Use 'wipe' command first");
                } else {
                    // Store pathogen data and prompt for name
                    if(slots[0].hasTagCompound()) {
                        pendingPathogenData = (NBTTagCompound)slots[0].stackTagCompound.copy();
                    }
                    awaitingName = true;
                    consoleLines.add("");
                    consoleLines.add("Enter disc name:");
                }
            }
        } else {
            consoleLines.add("MISMATCH: Breaking sample...");
            slots[0] = null; // Destroy sample on failure
            consoleLines.add("ERROR: Sample destroyed");
        }

        consoleLines.add("");
        isAnalyzing = false;
        progress = 0;

        // Keep only last 100 lines
        while(consoleLines.size() > 100) {
            consoleLines.remove(0);
        }

        this.markDirty();
    }

    /**
     * Displays compute power to the player
     */
    public void displayComputePower(EntityPlayer player) {
        System.out.println("[DEBUG] displayComputePower called for player: " + player.getDisplayName());
        if(!worldObj.isRemote) {
            String message = "§6Compute Power: §f" + computePower + " §7(" + serverRacks.size() + " racks connected)";
            System.out.println("[DEBUG] Sending message: " + message);
            player.addChatMessage(new ChatComponentText(message));
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        this.computePower = nbt.getInteger("computePower");
        this.power = nbt.getLong("power");
        this.progress = nbt.getInteger("progress");
        this.progressTime = nbt.getInteger("progressTime");
        this.connectedRacks = nbt.getInteger("connectedRacks");
        this.totalComputeUnits = nbt.getInteger("totalComputeUnits");
        this.utilizedComputeUnits = nbt.getInteger("utilizedComputeUnits");

        // Console data
        this.isAnalyzing = nbt.getBoolean("isAnalyzing");
        this.analyzingType = nbt.getString("analyzingType");
        this.analysisTicks = nbt.getInteger("analysisTicks");
        this.awaitingName = nbt.getBoolean("awaitingName");

        if(nbt.hasKey("pendingPathogenData")) {
            this.pendingPathogenData = nbt.getCompoundTag("pendingPathogenData");
        } else {
            this.pendingPathogenData = null;
        }

        consoleLines.clear();
        NBTTagList consoleList = nbt.getTagList("consoleLines", 8); // 8 = String
        for(int i = 0; i < consoleList.tagCount(); i++) {
            consoleLines.add(consoleList.getStringTagAt(i));
        }

        serverRacks.clear();
        NBTTagList list = nbt.getTagList("serverRacks", 10);
        for(int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound tag = list.getCompoundTagAt(i);
            serverRacks.add(new ChunkCoordinates(tag.getInteger("x"), tag.getInteger("y"), tag.getInteger("z")));
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        nbt.setInteger("computePower", computePower);
        nbt.setLong("power", power);
        nbt.setInteger("progress", progress);
        nbt.setInteger("progressTime", progressTime);
        nbt.setInteger("connectedRacks", connectedRacks);
        nbt.setInteger("totalComputeUnits", totalComputeUnits);
        nbt.setInteger("utilizedComputeUnits", utilizedComputeUnits);

        // Console data
        nbt.setBoolean("isAnalyzing", isAnalyzing);
        nbt.setString("analyzingType", analyzingType);
        nbt.setInteger("analysisTicks", analysisTicks);
        nbt.setBoolean("awaitingName", awaitingName);

        if(pendingPathogenData != null) {
            nbt.setTag("pendingPathogenData", pendingPathogenData);
        }

        NBTTagList consoleList = new NBTTagList();
        for(String line : consoleLines) {
            consoleList.appendTag(new NBTTagString(line));
        }
        nbt.setTag("consoleLines", consoleList);

        NBTTagList list = new NBTTagList();
        for(ChunkCoordinates coord : serverRacks) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger("x", coord.posX);
            tag.setInteger("y", coord.posY);
            tag.setInteger("z", coord.posZ);
            list.appendTag(tag);
        }
        nbt.setTag("serverRacks", list);
    }

    @Override
    public void serialize(ByteBuf buf) {
        super.serialize(buf);
        buf.writeInt(computePower);
        buf.writeLong(power);
        buf.writeInt(progress);
        buf.writeInt(progressTime);
        buf.writeInt(connectedRacks);
        buf.writeInt(totalComputeUnits);
        buf.writeInt(utilizedComputeUnits);

        // Sync console lines to client
        buf.writeInt(consoleLines.size());
        for(String line : consoleLines) {
            byte[] bytes = line.getBytes();
            buf.writeInt(bytes.length);
            buf.writeBytes(bytes);
        }

        // Sync analysis state
        buf.writeBoolean(isAnalyzing);
        buf.writeBoolean(awaitingName);
    }

    @Override
    public void deserialize(ByteBuf buf) {
        super.deserialize(buf);
        this.computePower = buf.readInt();
        this.power = buf.readLong();
        this.progress = buf.readInt();
        this.progressTime = buf.readInt();
        this.connectedRacks = buf.readInt();
        this.totalComputeUnits = buf.readInt();
        this.utilizedComputeUnits = buf.readInt();

        // Read console lines from server
        int lineCount = buf.readInt();
        consoleLines.clear();
        for(int i = 0; i < lineCount; i++) {
            int length = buf.readInt();
            byte[] bytes = new byte[length];
            buf.readBytes(bytes);
            consoleLines.add(new String(bytes));
        }

        // Read analysis state
        this.isAnalyzing = buf.readBoolean();
        this.awaitingName = buf.readBoolean();
    }

    @Override
    public void invalidate() {
        super.invalidate();
        clearAllConnections();
    }

    @Override
    public Container provideContainer(int ID, EntityPlayer player, World world, int x, int y, int z) {
        return new ContainerDecoComputer(player.inventory, this);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public Object provideGUI(int ID, EntityPlayer player, World world, int x, int y, int z) {
        return new GUIDecoComputer(player.inventory, this);
    }
}
