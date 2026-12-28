package org.eclipse.tradista.security.repo.workflow.guard;

import org.eclipse.tradista.core.common.exception.TradistaBusinessException;
import org.eclipse.tradista.core.workflow.model.mapping.WorkflowObjectAdapter;
import org.eclipse.tradista.security.repo.model.RepoTrade;
import org.eclipse.tradista.security.repo.service.RepoTradeBusinessDelegate;

import finance.tradista.flow.model.Guard;
import jakarta.persistence.Entity;
import jakarta.persistence.Transient;

/********************************************************************************
 * Copyright (c) 2024 Olivier Asuncion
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

@Entity
public class IsPartiallyTerminated extends Guard<WorkflowObjectAdapter<RepoTrade>> {

	@Transient
	private RepoTradeBusinessDelegate repoTradeBusinessDelegate;

	private static final long serialVersionUID = 1L;

	public IsPartiallyTerminated() {
		repoTradeBusinessDelegate = new RepoTradeBusinessDelegate();
		setPredicate(adapter -> {
			RepoTrade trade = adapter.getObject();
			// Get the previous state of the trade
			RepoTrade oldTrade = repoTradeBusinessDelegate.getRepoTradeById(trade.getId());
			// The guard returns true only if the notional has been reduced.
			boolean isPartiallyTerminated = (trade.getAmount().compareTo(oldTrade.getAmount()) == -1);
			if (!isPartiallyTerminated) {
				throw new TradistaBusinessException("The cash amount has not been reduced.");
			}
			return isPartiallyTerminated;
		});
	}

}