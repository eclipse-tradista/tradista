/********************************************************************************
 * Copyright (c) 2026 Olivier Asuncion
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Apache License, Version 2.0 which is available at
 * https://www.apache.org/licenses/LICENSE-2.0.
 * 
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations under
 * the License.
 * 
 * SPDX-License-Identifier: Apache-2.0
 ********************************************************************************/

package org.eclipse.tradista.core.workflow.ui.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import org.apache.commons.lang3.StringUtils;
import org.eclipse.tradista.core.action.constants.ActionConstants;
import org.eclipse.tradista.core.common.exception.TradistaBusinessException;
import org.eclipse.tradista.core.workflow.model.Status;
import org.eclipse.tradista.core.workflow.model.WorkflowObject;
import org.eclipse.tradista.core.workflow.service.WorkflowBusinessDelegate;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;

@ExtendWith(MockitoExtension.class)
class WorkflowActionsPaneTest {

	@Mock
	private WorkflowBusinessDelegate workflowBusinessDelegate;

	@BeforeAll
	static void initJavaFxToolkit() {
		try {
			Platform.startup(() -> {
			});
		} catch (IllegalStateException _) {
			// Toolkit already initialized
		}
	}

	@Test
	void testUpdateWithNoActionsHidesPane() throws TradistaBusinessException {
		WorkflowActionsPane pane = new WorkflowActionsPane(workflowBusinessDelegate);

		pane.update(null);
		assertFalse(pane.isVisible());
		assertFalse(pane.isManaged());
		assertTrue(pane.getChildren().isEmpty());

		WorkflowObject wo = mock(WorkflowObject.class);
		Status terminal = new Status();
		terminal.setName("CANCELLED");
		when(wo.getStatus()).thenReturn(terminal);
		when(wo.getWorkflow()).thenReturn("Commercial");
		when(workflowBusinessDelegate.getAvailableActionsFromStatus("Commercial", terminal))
				.thenReturn(Collections.emptySet());

		pane.update(wo);
		assertFalse(pane.isVisible());
		assertFalse(pane.isManaged());
		assertTrue(pane.getChildren().isEmpty());
	}

	@Test
	void testUpdateWithSingleActionDisplaysButtonAndInvokesCallback() throws TradistaBusinessException {
		WorkflowObject wo = mock(WorkflowObject.class);
		Status draft = new Status();
		draft.setName("DRAFT");
		when(wo.getStatus()).thenReturn(draft);
		when(wo.getWorkflow()).thenReturn("Commercial");
		when(workflowBusinessDelegate.getAvailableActionsFromStatus("Commercial", draft))
				.thenReturn(Set.of(ActionConstants.CREATE));

		AtomicReference<String> invoked = new AtomicReference<>();
		WorkflowActionsPane pane = new WorkflowActionsPane(workflowBusinessDelegate);
		pane.setOnAction(invoked::set);

		pane.update(wo);

		assertTrue(pane.isVisible());
		assertTrue(pane.isManaged());
		assertEquals(1, pane.getChildren().size());

		Button button = assertInstanceOf(Button.class, pane.getChildren().get(0));
		assertEquals("Create", button.getText());
		button.fire();
		assertEquals(ActionConstants.CREATE, invoked.get());
	}

	@SuppressWarnings("unchecked")
	@Test
	void testUpdateWithMultipleActionsDisplaysComboBoxAndApplyButton() throws TradistaBusinessException {
		WorkflowObject wo = mock(WorkflowObject.class);
		Status proforma = new Status();
		proforma.setName("PROFORMA");
		when(wo.getStatus()).thenReturn(proforma);
		when(wo.getWorkflow()).thenReturn("Commercial");
		when(workflowBusinessDelegate.getAvailableActionsFromStatus("Commercial", proforma))
				.thenReturn(Set.of(ActionConstants.UPDATE, "CONFIRM_ORDER", "CANCEL"));

		AtomicReference<String> invoked = new AtomicReference<>();
		WorkflowActionsPane pane = new WorkflowActionsPane(workflowBusinessDelegate);
		pane.setOnAction(invoked::set);

		pane.update(wo);

		assertTrue(pane.isVisible());
		assertTrue(pane.isManaged());
		assertEquals(3, pane.getChildren().size());

		Label label = assertInstanceOf(Label.class, pane.getChildren().get(0));
		assertEquals("Action:", label.getText());

		ComboBox<String> comboBox = assertInstanceOf(ComboBox.class, pane.getChildren().get(1));
		assertEquals(List.of("CANCEL", "CONFIRM_ORDER", ActionConstants.UPDATE), comboBox.getItems());
		assertEquals("Confirm Order", comboBox.getConverter().toString("CONFIRM_ORDER"));
		assertEquals("CANCEL", comboBox.getValue());

		comboBox.setValue(ActionConstants.UPDATE);
		Button applyButton = assertInstanceOf(Button.class, pane.getChildren().get(2));
		assertEquals("Apply", applyButton.getText());
		applyButton.fire();
		assertEquals(ActionConstants.UPDATE, invoked.get());
	}

	@Test
	void testFormatActionLabel() {
		assertEquals(StringUtils.EMPTY, WorkflowActionsPane.formatActionLabel(null));
		assertEquals("Create", WorkflowActionsPane.formatActionLabel(ActionConstants.CREATE));
		assertEquals("Update", WorkflowActionsPane.formatActionLabel(ActionConstants.UPDATE));
		assertEquals("Partially Terminate", WorkflowActionsPane.formatActionLabel(ActionConstants.PARTIALLY_TERMINATE));
	}

}