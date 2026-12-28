package org.eclipse.tradista.security.specificrepo.service;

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
import org.eclipse.tradista.security.repo.trade.RepoTradeUtil;
import org.eclipse.tradista.security.specificrepo.messaging.SpecificRepoTradeEvent;
import org.eclipse.tradista.security.specificrepo.model.SpecificRepoTrade;
import org.eclipse.tradista.security.specificrepo.persistence.SpecificRepoTradeSQL;
import org.jboss.ejb3.annotation.SecurityDomain;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.annotation.security.PermitAll;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;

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

@SecurityDomain(value = "other")
@PermitAll
@Stateless
public class SpecificRepoTradeServiceBean implements SpecificRepoTradeService {

	private static final Logger logger = LoggerFactory.getLogger(SpecificRepoTradeServiceBean.class);

	@EJB
	private LocalCoreMessagingService messagingConfigurationService;

	@EJB
	private TradeService tradeService;

	@EJB
	private LocalWorkflowService workflowService;

	@ProductScope(value = SpecificRepoTrade.SPECIFIC_REPO, mode = ProductScopeMode.ON_CREATION)
	@Override
	public long saveSpecificRepoTrade(@CheckTradeAccess SpecificRepoTrade trade, String action)
			throws TradistaBusinessException {
		tradeService.checkTradeBasics(trade);
		SpecificRepoTradeEvent event = new SpecificRepoTradeEvent();
		long result;
		if (trade.getId() != 0) {
			SpecificRepoTrade oldTrade = SpecificRepoTradeSQL.getTradeById(trade.getId());
			event.setOldTrade(oldTrade);
		} else {
			Status initialStatus = workflowService.getInitialStatus(trade.getWorkflow());
			trade.setStatus(initialStatus);
			logger.info("Initializing status of new specific repo trade to '{}'.",
					initialStatus != null ? initialStatus.getName() : null);
		}

		RepoTradeUtil.getAllocatedCollateral(trade);

		if (!StringUtils.isEmpty(action)) {
			trade = workflowService.applyAction(trade, action);
		}

		event.setTrade(trade);
		event.setAppliedAction(action);
		result = SpecificRepoTradeSQL.saveSpecificRepoTrade(trade);

		messagingConfigurationService.publishEvent(event);

		return result;
	}

	@Override
	public SpecificRepoTrade getSpecificRepoTradeById(long id) {
		return SpecificRepoTradeSQL.getTradeById(id);
	}

	@Override
	public Map<Security, Map<Book, BigDecimal>> getAllocatedCollateral(@CheckTradeAccess SpecificRepoTrade trade)
			throws TradistaBusinessException {
		return RepoTradeUtil.getAllocatedCollateral(trade);
	}

}