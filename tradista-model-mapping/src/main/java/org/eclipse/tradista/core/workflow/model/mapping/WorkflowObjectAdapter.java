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

package org.eclipse.tradista.core.workflow.model.mapping;

import org.eclipse.tradista.core.common.model.TradistaModelUtil;
import org.eclipse.tradista.core.common.model.TradistaObject;
import org.eclipse.tradista.core.workflow.model.WorkflowObject;

import finance.tradista.flow.model.Status;
import finance.tradista.flow.model.Workflow;

/**
 * Generic adapter bridging any Eclipse Tradista {@link WorkflowObject} domain
 * entity to {@code tradista-flow}'s
 * {@link finance.tradista.flow.model.WorkflowObject}.
 *
 * @param <T> the Tradista domain entity type
 */
public class WorkflowObjectAdapter<T extends TradistaObject & WorkflowObject>
		implements finance.tradista.flow.model.WorkflowObject {

	private T object;

	private Workflow<?> workflow;

	public WorkflowObjectAdapter(T object, Workflow<?> workflow) {
		this.object = object;
		this.workflow = workflow;
	}

	public T getObject() {
		return object;
	}

	public void setObject(T object) {
		this.object = object;
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	@Override
	public Status getStatus() {
		return object != null ? StatusMapper.map(object.getStatus(), workflow) : null;
	}

	@SuppressWarnings("rawtypes")
	@Override
	public void setStatus(Status status) {
		if (object != null) {
			object.setStatus(StatusMapper.map(status));
		}
	}

	@Override
	public String getWorkflow() {
		if (workflow != null) {
			return workflow.getName();
		}
		return object != null ? object.getWorkflow() : null;
	}

	@SuppressWarnings("unchecked")
	@Override
	public WorkflowObjectAdapter<T> clone() throws CloneNotSupportedException {
		WorkflowObjectAdapter<T> cloned = (WorkflowObjectAdapter<T>) super.clone();
		if (this.object != null) {
			cloned.object = TradistaModelUtil.clone(this.object);
		}
		if (this.workflow != null) {
			cloned.workflow = this.workflow.clone();
		}
		return cloned;
	}

}