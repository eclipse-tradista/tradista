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

package org.eclipse.tradista.core.workflow.ui.controller;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.eclipse.tradista.core.action.constants.ActionConstants;
import org.eclipse.tradista.core.common.exception.TradistaBusinessException;
import org.eclipse.tradista.core.common.exception.TradistaTechnicalException;
import org.eclipse.tradista.core.workflow.model.WorkflowObject;
import org.eclipse.tradista.core.workflow.service.WorkflowBusinessDelegate;
import org.springframework.util.CollectionUtils;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

@Named
@ApplicationScoped
public class WorkflowActionsController {

	@Inject
	private WorkflowBusinessDelegate workflowBusinessDelegate;

	public List<String> getAvailableActions(WorkflowObject workflowObject) {
		if (workflowObject == null || workflowObject.getStatus() == null) {
			return Collections.emptyList();
		}
		try {
			String workflowName = workflowObject.getWorkflow();
			if (StringUtils.isBlank(workflowName)) {
				return Collections.emptyList();
			}
			Set<String> actions = workflowBusinessDelegate.getAvailableActionsFromStatus(workflowName,
					workflowObject.getStatus());
			if (CollectionUtils.isEmpty(actions)) {
				return Collections.emptyList();
			}
			List<String> sortedActions = new ArrayList<>(actions);
			Collections.sort(sortedActions);
			return sortedActions;
		} catch (TradistaBusinessException | TradistaTechnicalException _) {
			return Collections.emptyList();
		}
	}

	public boolean isEditable(WorkflowObject workflowObject) {
		List<String> actions = getAvailableActions(workflowObject);
		return actions.contains(ActionConstants.CREATE) || actions.contains(ActionConstants.UPDATE);
	}

	public String formatActionLabel(String action) {
		if (StringUtils.isBlank(action)) {
			return StringUtils.EMPTY;
		}
		return Arrays.stream(action.split("_")).filter(part -> !part.isEmpty())
				.map(part -> StringUtils.capitalize(part.toLowerCase(Locale.ROOT))).collect(Collectors.joining(" "));
	}

}