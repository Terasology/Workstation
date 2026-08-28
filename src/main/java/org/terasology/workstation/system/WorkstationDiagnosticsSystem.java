// Copyright 2026 The Terasology Foundation
// SPDX-License-Identifier: Apache-2.0

package org.terasology.workstation.system;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.terasology.engine.entitySystem.entity.EntityRef;
import org.terasology.engine.entitySystem.systems.BaseComponentSystem;
import org.terasology.engine.entitySystem.systems.RegisterSystem;
import org.terasology.engine.input.cameraTarget.CameraTargetSystem;
import org.terasology.engine.logic.console.commandSystem.annotations.Command;
import org.terasology.engine.registry.In;
import org.terasology.gestalt.entitysystem.event.ReceiveEvent;
import org.terasology.module.inventory.components.InventoryComponent;
import org.terasology.module.inventory.events.InventorySlotChangedEvent;
import org.terasology.module.inventory.systems.InventoryDiagnosticsSystem;
import org.terasology.module.inventory.systems.InventoryManager;
import org.terasology.workstation.component.WorkstationComponent;

/**
 * Diagnostic tools for chasing workstation inventory save/load item-loss bugs. Originally in JoshariasSurvival,
 * moved here since a workstation's inventory is Workstation's own concern - see
 * Terasology/JoshariasSurvival#77. Labels output as WORKSTATION vs plain inventory, which is why this lives here
 * rather than in Inventory itself (Inventory has no reason to depend on Workstation for that).
 */
@RegisterSystem
public class WorkstationDiagnosticsSystem extends BaseComponentSystem {
    private static final Logger logger = LoggerFactory.getLogger(WorkstationDiagnosticsSystem.class);

    @In
    private InventoryManager inventoryManager;

    @In
    private CameraTargetSystem cameraTargetSystem;

    /**
     * Diagnostic: at DEBUG level, trace inventory slot changes on workstations specifically - silent otherwise.
     * Enable by raising this class's log level (e.g. in logback.xml). The equivalent trace for plain inventories
     * lives in Inventory's own InventoryDiagnosticsSystem.
     */
    @ReceiveEvent
    public void onInventorySlotChanged(InventorySlotChangedEvent event, EntityRef entity, WorkstationComponent workstationComponent) {
        if (!logger.isDebugEnabled()) {
            return;
        }
        logger.debug("workstationInventoryTrace: entity id={} slot={} old={} new={}",
                entity.getId(),
                event.getSlot(),
                InventoryDiagnosticsSystem.describeItem(event.getOldItem()),
                InventoryDiagnosticsSystem.describeItem(event.getNewItem()));
    }

    @Command(shortDescription = "Diagnostic: dump inventory slot contents of the block/entity you're looking at",
            runOnServer = true)
    public String workstationDump() {
        EntityRef target = cameraTargetSystem.getTarget();
        if (!target.exists()) {
            return "Not looking at anything with a target.";
        }
        if (!target.hasComponent(InventoryComponent.class)) {
            return "Target (id=" + target.getId() + ") has no inventory.";
        }
        String header = String.format("Target id=%d isWorkstation=%b%n", target.getId(),
                target.hasComponent(WorkstationComponent.class));
        return header + InventoryDiagnosticsSystem.dumpSlots(target, inventoryManager);
    }
}
