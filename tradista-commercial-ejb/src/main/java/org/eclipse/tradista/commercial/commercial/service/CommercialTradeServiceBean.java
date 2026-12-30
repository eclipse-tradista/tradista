package org.eclipse.tradista.commercial.commercial.service;

import org.apache.commons.lang3.StringUtils;
import org.eclipse.tradista.commercial.commercial.messaging.CommercialTradeEvent;
import org.eclipse.tradista.commercial.commercial.model.CommercialTrade;
import org.eclipse.tradista.commercial.commercial.persistence.CommercialTradeSQL;
import org.eclipse.tradista.core.action.constants.ActionConstants;
import org.eclipse.tradista.core.common.exception.TradistaBusinessException;
import org.eclipse.tradista.core.common.messaging.service.LocalCoreMessagingService;
import org.eclipse.tradista.core.workflow.model.Status;
import org.eclipse.tradista.core.workflow.service.LocalWorkflowService;
import org.jboss.ejb3.annotation.SecurityDomain;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.annotation.security.PermitAll;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;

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

@SecurityDomain(value = "other")
@PermitAll
@Stateless
public class CommercialTradeServiceBean implements CommercialTradeService {

	private static final Logger logger = LoggerFactory.getLogger(CommercialTradeServiceBean.class);

	@EJB
	private LocalCoreMessagingService messagingConfigurationService;

	@EJB
	private LocalWorkflowService workflowService;

	@Override
	public long saveCommercialTrade(CommercialTrade trade) throws TradistaBusinessException {
		CommercialTradeEvent event = new CommercialTradeEvent();
		String action;
		if (trade.getId() != 0) {
			CommercialTrade oldTrade = CommercialTradeSQL.getTradeById(trade.getId());
			if (oldTrade == null) {
				throw new TradistaBusinessException(
						String.format("The commercial trade %s was not found.", trade.getId()));
			}
			event.setOldTrade(oldTrade);
			trade.setStatus(oldTrade.getStatus());
			action = ActionConstants.UPDATE;
		} else {
			Status initialStatus = workflowService.getInitialStatus(trade.getWorkflow());
			trade.setStatus(initialStatus);
			logger.info("Initializing status of new commercial trade to '{}'.",
					initialStatus != null ? initialStatus.getName() : null);
			action = ActionConstants.CREATE;
		}

		trade = workflowService.applyAction(trade, action);

		event.setTrade(trade);
		event.setAppliedAction(action);
		long result = CommercialTradeSQL.saveTrade(trade);
		messagingConfigurationService.publishEvent(event);
		return result;
	}

	@Deprecated(forRemoval = true, since = "3.4.0")
	@Override
	public long saveCommercialTrade(CommercialTrade trade, String action) throws TradistaBusinessException {
		if (StringUtils.isBlank(action)) {
			throw new TradistaBusinessException("The action is mandatory.");
		}
		if (ActionConstants.CREATE.equals(action) || ActionConstants.UPDATE.equals(action)) {
			return saveCommercialTrade(trade);
		}
		return applyAction(trade.getId(), action).getId();
	}

	@Override
	public CommercialTrade applyAction(long tradeId, String action) throws TradistaBusinessException {
		if (ActionConstants.CREATE.equals(action) || ActionConstants.UPDATE.equals(action)) {
			throw new TradistaBusinessException(
					String.format("Action '%s' must be performed via saveCommercialTrade.", action));
		}
		CommercialTrade oldTrade = CommercialTradeSQL.getTradeById(tradeId);
		if (oldTrade == null) {
			throw new TradistaBusinessException(String.format("The commercial trade %s was not found.", tradeId));
		}
		CommercialTrade trade = CommercialTradeSQL.getTradeById(tradeId);
		trade = workflowService.applyAction(trade, action);

		CommercialTradeEvent event = new CommercialTradeEvent();
		event.setOldTrade(oldTrade);
		event.setTrade(trade);
		event.setAppliedAction(action);
		CommercialTradeSQL.saveTrade(trade);
		messagingConfigurationService.publishEvent(event);
		return trade;
	}

	@Override
	public CommercialTrade getCommercialTradeById(long id) {
		return CommercialTradeSQL.getTradeById(id);
	}

}