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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.net.URL;
import java.util.Arrays;
import java.util.Collection;

import org.eclipse.elk.alg.layered.options.LayeredOptions;
import org.eclipse.elk.alg.layered.options.OrderingStrategy;
import org.eclipse.elk.core.RecursiveGraphLayoutEngine;
import org.eclipse.elk.core.options.CoreOptions;
import org.eclipse.elk.core.util.BasicProgressMonitor;
import org.eclipse.elk.core.util.persistence.ElkGraphResourceFactory;
import org.eclipse.elk.graph.ElkNode;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.junit.BeforeClass;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.junit.runners.Parameterized.Parameters;

/** Both E-BookStore exports must keep model ordering without the bestSweep NPE. */
@RunWith(Parameterized.class)
public class LayerSweepEBookStoreTest {

    private final String fixtureName;

    public LayerSweepEBookStoreTest(final String fixtureName) {
        this.fixtureName = fixtureName;
    }

    @BeforeClass
    public static void initializeLayout() {
        CompoundNodeMinimumSizeTest.initializeLayout();
    }

    @Parameters(name = "{0}")
    public static Collection<Object[]> fixtures() {
        return Arrays.asList(new Object[][] {
                {"ebookstore-package-input.elkg"}, {"ebookstore-package-input-latest.elkg"}});
    }

    @Test
    public void packageDiagramWithInitialModelOrderCanBeLaidOut() {
        URL fixture = getClass().getResource("/models/" + fixtureName);
        assertNotNull("The test runner must copy the model fixtures", fixture);
        ResourceSet resources = new ResourceSetImpl();
        resources.getResourceFactoryRegistry().getExtensionToFactoryMap().put("elkg", new ElkGraphResourceFactory());
        Resource resource = resources.getResource(URI.createURI(fixture.toExternalForm()), true);
        assertTrue(resource.getErrors().toString(), resource.getErrors().isEmpty());
        ElkNode graph = (ElkNode) resource.getContents().get(0);
        assertFalse("An exported frozen graph would skip the layout", graph.getProperty(CoreOptions.NO_LAYOUT));
        assertEquals(OrderingStrategy.NODES_AND_EDGES,
                graph.getProperty(LayeredOptions.CONSIDER_MODEL_ORDER_STRATEGY));
        int childCount = graph.getChildren().size();

        new RecursiveGraphLayoutEngine().layout(graph, new BasicProgressMonitor());

        assertEquals(childCount, graph.getChildren().size());
        assertTrue(Double.isFinite(graph.getWidth()) && graph.getWidth() > 0);
        assertTrue(Double.isFinite(graph.getHeight()) && graph.getHeight() > 0);
    }
}
