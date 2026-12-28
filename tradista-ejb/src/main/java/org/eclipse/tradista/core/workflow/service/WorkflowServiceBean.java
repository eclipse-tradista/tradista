package org.eclipse.tradista.core.workflow.service;

import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;

import org.apache.commons.lang3.StringUtils;
import org.eclipse.tradista.core.common.exception.TradistaBusinessException;
import org.eclipse.tradista.core.common.exception.TradistaTechnicalException;
import org.eclipse.tradista.core.common.model.TradistaObject;
import org.eclipse.tradista.core.message.model.IncomingMessage;
import org.eclipse.tradista.core.message.model.OutgoingMessage;
import org.eclipse.tradista.core.message.service.MessageBusinessDelegate;
import org.eclipse.tradista.core.workflow.model.Status;
import org.eclipse.tradista.core.workflow.model.Workflow;
import org.eclipse.tradista.core.workflow.model.WorkflowObject;
import org.eclipse.tradista.core.workflow.model.mapping.StatusMapper;
import org.eclipse.tradista.core.workflow.model.mapping.WorkflowMapper;
import org.eclipse.tradista.core.workflow.model.mapping.WorkflowObjectAdapter;
import org.jboss.ejb3.annotation.SecurityDomain;
import org.springframework.util.CollectionUtils;

import finance.tradista.flow.exception.TradistaFlowBusinessException;
import finance.tradista.flow.exception.TradistaFlowTechnicalException;
import finance.tradista.flow.service.WorkflowManager;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.security.PermitAll;
import jakarta.ejb.Stateless;

/********************************************************************************
 * Copyright (c) 2023 Olivier Asuncion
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

@SecurityDomain(value = "other")
@PermitAll
@Stateless
public class WorkflowServiceBean implements WorkflowService, LocalWorkflowService {

	private MessageBusinessDelegate messageBusinessDelegate;

	@PostConstruct
	private void initialize() {
		messageBusinessDelegate = new MessageBusinessDelegate();
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	@Override
	public <T extends TradistaObject & WorkflowObject> T applyAction(T workflowObject, String action)
			throws TradistaBusinessException {
		if (workflowObject == null) {
			throw new TradistaBusinessException("The workflow object cannot be null.");
		}
		if (StringUtils.isBlank(action)) {
			return workflowObject;
		}
		try {
			finance.tradista.flow.model.Workflow workflow = WorkflowManager
					.getWorkflowByName(workflowObject.getWorkflow());
			WorkflowObjectAdapter<T> adapter = new WorkflowObjectAdapter<>(workflowObject, workflow);
			adapter = WorkflowManager.applyAction(adapter, action);
			T result = adapter.getObject();
			workflowObject.setStatus(result.getStatus());
			return result;
		} catch (TradistaFlowBusinessException tfbe) {
			throw new TradistaBusinessException(tfbe.getMessage());
		} catch (TradistaFlowTechnicalException tfte) {
			throw new TradistaTechnicalException(tfte.getMessage());
		}
	}

	@Override
	public Workflow getWorkflowByName(String name) throws TradistaBusinessException {
		finance.tradista.flow.model.Workflow<?> workflow;
		Workflow workflowResult = null;
		try {
			workflow = WorkflowManager.getWorkflowByName(name);
		} catch (TradistaFlowBusinessException tfbe) {
			throw new TradistaBusinessException(tfbe);
		}
		if (workflow != null) {
			workflowResult = WorkflowMapper.map(workflow);
		}
		return workflowResult;
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	@Override
	public Set<String> getAvailableActionsFromStatus(String workflowName, Status status)
			throws TradistaBusinessException {
		finance.tradista.flow.model.Workflow workflow;
		Set<String> actionNames = null;
		try {
			workflow = WorkflowManager.getWorkflowByName(workflowName);
		} catch (TradistaFlowBusinessException tfbe) {
			throw new TradistaBusinessException(tfbe);
		}
		if (workflow != null) {
			actionNames = workflow.getAvailableActionsFromStatus(StatusMapper.map(status, workflow));
		} else {
			throw new TradistaBusinessException(String.format("The workflow %s cannot be found", workflowName));
		}
		return actionNames;
	}

	@Override
	public Status getInitialStatus(String workflowName) throws TradistaBusinessException {
		finance.tradista.flow.model.Workflow<?> workflow;
		try {
			workflow = WorkflowManager.getWorkflowByName(workflowName);
		} catch (TradistaFlowBusinessException tfbe) {
			throw new TradistaBusinessException(tfbe);
		}
		if (workflow != null) {
			return StatusMapper.map(workflow.getInitialStatus());
		} else {
			throw new TradistaBusinessException(String.format("The workflow %s cannot be found", workflowName));
		}
	}

	@Override
	public Set<String> getAllMessageStatusNames() {
		final String MESSAGE = "Message";
		Set<String> messageTypes = messageBusinessDelegate.getAllMessageTypes();
		Set<String> workflowNames = new HashSet<>();
		Set<String> result = null;
		workflowNames.add(IncomingMessage.INCOMING + MESSAGE);
		workflowNames.add(OutgoingMessage.OUTGOING + MESSAGE);
		for (String mt : messageTypes) {
			workflowNames.add(mt + "." + IncomingMessage.INCOMING + MESSAGE);
			workflowNames.add(mt + "." + OutgoingMessage.OUTGOING + MESSAGE);
		}
		if (!CollectionUtils.isEmpty(messageTypes)) {
			try {
				Set<String> statuses = WorkflowManager
						.getStatusesByWorkflowNames(workflowNames.toArray(new String[workflowNames.size()]));
				result = statuses != null ? new TreeSet<>(statuses) : null;
			} catch (TradistaFlowBusinessException _) {
			}
		}
		return result;
	}

}