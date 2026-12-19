/*******************************************************************************
 * Copyright (c) 2026 Obeo and others.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/.
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.elk.alg.layered;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.eclipse.elk.alg.layered.options.LayeredOptions;
import org.eclipse.elk.alg.layered.options.OrderingStrategy;
import org.eclipse.elk.core.RecursiveGraphLayoutEngine;
import org.eclipse.elk.core.options.CoreOptions;
import org.eclipse.elk.core.options.Direction;
import org.eclipse.elk.core.options.HierarchyHandling;
import org.eclipse.elk.core.util.BasicProgressMonitor;
import org.eclipse.elk.graph.ElkEdge;
import org.eclipse.elk.graph.ElkNode;
import org.eclipse.elk.graph.util.ElkGraphUtil;
import org.junit.BeforeClass;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.junit.runners.Parameterized.Parameters;

/** External ports need no reordering when the initial model order already has no crossings. */
@RunWith(Parameterized.class)
public class LayerSweepExternalPortsTest {

    private final Direction direction;
    private final OrderingStrategy ordering;

    public LayerSweepExternalPortsTest(final Direction direction, final OrderingStrategy ordering) {
        this.direction = direction;
        this.ordering = ordering;
    }

    @BeforeClass
    public static void initializeLayout() {
        CompoundNodeMinimumSizeTest.initializeLayout();
    }

    @Parameters(name = "{0}, {1}")
    public static Collection<Object[]> configurations() {
        List<Object[]> configurations = new ArrayList<>();
        for (Direction direction : new Direction[] {Direction.UP, Direction.DOWN, Direction.LEFT, Direction.RIGHT}) {
            for (OrderingStrategy ordering : new OrderingStrategy[] {
                    OrderingStrategy.NODES_AND_EDGES, OrderingStrategy.NONE}) {
                configurations.add(new Object[] {direction, ordering});
            }
        }
        return configurations;
    }

    @Test
    public void crossHierarchyEdgeIsRoutedWithoutChangingItsEndpoints() {
        ElkNode graph = ElkGraphUtil.createGraph();
        ElkNode parent = ElkGraphUtil.createNode(graph);
        ElkNode child = ElkGraphUtil.createNode(parent);
        child.setDimensions(40, 30);
        ElkNode outside = ElkGraphUtil.createNode(graph);
        outside.setDimensions(40, 30);
        ElkEdge edge = ElkGraphUtil.createSimpleEdge(outside, child);
        RecursiveGraphLayoutEngine engine = new RecursiveGraphLayoutEngine();

        for (int iteration = 0; iteration < 5; iteration++) {
            graph.setProperty(CoreOptions.ALGORITHM, "org.eclipse.elk.layered");
            graph.setProperty(CoreOptions.HIERARCHY_HANDLING, HierarchyHandling.INCLUDE_CHILDREN);
            graph.setProperty(CoreOptions.DIRECTION, direction);
            parent.setProperty(LayeredOptions.CONSIDER_MODEL_ORDER_STRATEGY, ordering);
            engine.layout(graph, new BasicProgressMonitor());

            assertEquals(2, graph.getChildren().size());
            assertSame(parent, child.getParent());
            assertSame(graph, outside.getParent());
            assertSame(outside, edge.getSources().get(0));
            assertSame(child, edge.getTargets().get(0));
            assertFalse("The cross-hierarchy edge must have a computed route", edge.getSections().isEmpty());
            assertTrue(Double.isFinite(graph.getWidth()) && graph.getWidth() > 0);
            assertTrue(Double.isFinite(graph.getHeight()) && graph.getHeight() > 0);
        }
    }
}
