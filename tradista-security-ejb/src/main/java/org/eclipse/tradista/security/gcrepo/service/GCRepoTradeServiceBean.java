package org.eclipse.tradista.security.gcrepo.service;

import java.math.BigDecimal;
import java.util.Map;

import org.apache.commons.lang3.StringUtils;
import org.eclipse.tradista.core.book.model.Book;
import org.eclipse.tradista.core.common.exception.TradistaBusinessException;
import org.eclipse.tradista.core.common.messaging.service.LocalCoreMessagingService;
import org.eclipse.tradista.core.trade.service.CheckTradeAccess;
import org.eclipse.tradista.core.trade.service.ProductScope;
import org.eclipse.tradista.core.trade.service.ProductScopeMode;
import org.eclipse.tradista.core.trade.service.TradeService;
import org.eclipse.tradista.core.workflow.model.Status;
import org.eclipse.tradista.core.workflow.service.LocalWorkflowService;
import org.eclipse.tradista.security.common.model.Security;
import org.eclipse.tradista.security.gcrepo.messaging.GCRepoTradeEvent;
import org.eclipse.tradista.security.gcrepo.model.GCRepoTrade;
import org.eclipse.tradista.security.gcrepo.persistence.GCRepoTradeSQL;
import org.eclipse.tradista.security.repo.trade.RepoTradeUtil;
import org.jboss.ejb3.annotation.SecurityDomain;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.annotation.security.PermitAll;
import jakarta.ejb.EJB;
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
public class GCRepoTradeServiceBean implements GCRepoTradeService {

	private static final Logger logger = LoggerFactory.getLogger(GCRepoTradeServiceBean.class);

	@EJB
	private LocalCoreMessagingService messagingConfigurationService;

	@EJB
	private TradeService tradeService;

	@EJB
	private LocalWorkflowService workflowService;

	@ProductScope(value = GCRepoTrade.GC_REPO, mode = ProductScopeMode.ON_CREATION)
	@Override
	public long saveGCRepoTrade(@CheckTradeAccess GCRepoTrade trade, String action) throws TradistaBusinessException {
		tradeService.checkTradeBasics(trade);
		GCRepoTradeEvent event = new GCRepoTradeEvent();
		long result;
		if (trade.getId() != 0) {
			GCRepoTrade oldTrade = GCRepoTradeSQL.getTradeById(trade.getId());
			event.setOldTrade(oldTrade);
		} else {
			Status initialStatus = workflowService.getInitialStatus(trade.getWorkflow());
			trade.setStatus(initialStatus);
			logger.info("Initializing status of new GC repo trade to '{}'.",
					initialStatus != null ? initialStatus.getName() : null);
		}

		RepoTradeUtil.getAllocatedCollateral(trade);

		if (!StringUtils.isEmpty(action)) {
			trade = workflowService.applyAction(trade, action);
		}

		event.setTrade(trade);
		event.setAppliedAction(action);
		result = GCRepoTradeSQL.saveGCRepoTrade(trade);

		messagingConfigurationService.publishEvent(event);

		return result;
	}

	@Override
	public GCRepoTrade getGCRepoTradeById(long id) {
		return GCRepoTradeSQL.getTradeById(id);
	}

	@Override
	public Map<Security, Map<Book, BigDecimal>> getAllocatedCollateral(@CheckTradeAccess GCRepoTrade trade)
			throws TradistaBusinessException {
		return RepoTradeUtil.getAllocatedCollateral(trade);
	}

}