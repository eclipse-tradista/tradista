package org.eclipse.tradista.security.specificrepo.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import org.apache.commons.lang3.StringUtils;
import org.eclipse.tradista.core.action.constants.ActionConstants;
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
	public long saveSpecificRepoTrade(@CheckTradeAccess SpecificRepoTrade trade) throws TradistaBusinessException {
		tradeService.checkTradeBasics(trade);
		SpecificRepoTradeEvent event = new SpecificRepoTradeEvent();
		String action;
		if (trade.getId() != 0) {
			SpecificRepoTrade oldTrade = SpecificRepoTradeSQL.getTradeById(trade.getId());
			if (oldTrade == null) {
				throw new TradistaBusinessException(
						String.format("The specific repo trade %s was not found.", trade.getId()));
			}
			event.setOldTrade(oldTrade);
			trade.setStatus(oldTrade.getStatus());
			action = ActionConstants.UPDATE;
		} else {
			Status initialStatus = workflowService.getInitialStatus(trade.getWorkflow());
			trade.setStatus(initialStatus);
			logger.info("Initializing status of new specific repo trade to '{}'.",
					initialStatus != null ? initialStatus.getName() : null);
			action = ActionConstants.CREATE;
		}

		RepoTradeUtil.getAllocatedCollateral(trade);

		trade = workflowService.applyAction(trade, action);

		event.setTrade(trade);
		event.setAppliedAction(action);
		long result = SpecificRepoTradeSQL.saveSpecificRepoTrade(trade);

		messagingConfigurationService.publishEvent(event);

		return result;
	}

	@Deprecated(forRemoval = true, since = "3.4.0")
	@Override
	public long saveSpecificRepoTrade(@CheckTradeAccess SpecificRepoTrade trade, String action)
			throws TradistaBusinessException {
		if (StringUtils.isBlank(action)) {
			throw new TradistaBusinessException("The action is mandatory.");
		}
		if (ActionConstants.CREATE.equals(action) || ActionConstants.UPDATE.equals(action)) {
			return saveSpecificRepoTrade(trade);
		}
		if (ActionConstants.PARTIALLY_TERMINATE.equals(action)) {
			if (trade.getPartialTerminations() == null || trade.getPartialTerminations().isEmpty()) {
				throw new TradistaBusinessException("Partial termination details are mandatory.");
			}
			Map.Entry<LocalDate, BigDecimal> entry = trade.getPartialTerminations().entrySet().iterator().next();
			return partiallyTerminate(trade.getId(), entry.getKey(), entry.getValue()).getId();
		}
		if (ActionConstants.ALLOCATE.equals(action)) {
			return allocate(trade.getId(), trade.getCollateralToAdd()).getId();
		}
		if (ActionConstants.SUBSTITUTE.equals(action)) {
			return substitute(trade.getId(), trade.getCollateralToAdd(), trade.getCollateralToRemove()).getId();
		}
		return applyAction(trade.getId(), action).getId();
	}

	@Override
	public SpecificRepoTrade applyAction(long tradeId, String action) throws TradistaBusinessException {
		if (ActionConstants.CREATE.equals(action) || ActionConstants.UPDATE.equals(action)) {
			throw new TradistaBusinessException(
					String.format("Action '%s' must be performed via saveSpecificRepoTrade.", action));
		}
		if (ActionConstants.PARTIALLY_TERMINATE.equals(action) || ActionConstants.ALLOCATE.equals(action)
				|| ActionConstants.SUBSTITUTE.equals(action)) {
			throw new TradistaBusinessException(
					String.format("Action '%s' must be performed via its dedicated method.", action));
		}
		return applyActionOnPersistedTrade(tradeId, action, null);
	}

	@Override
	public SpecificRepoTrade partiallyTerminate(long tradeId, LocalDate date, BigDecimal amount)
			throws TradistaBusinessException {
		return applyActionOnPersistedTrade(tradeId, ActionConstants.PARTIALLY_TERMINATE, trade -> {
			if (amount.compareTo(trade.getAmount()) >= 0) {
				throw new TradistaBusinessException(
						"The partial termination amount must be lower than the trade amount.");
			}
			trade.setAmount(trade.getAmount().subtract(amount));
			trade.addParTialTermination(date, amount);
		});
	}

	@Override
	public SpecificRepoTrade allocate(long tradeId, Map<Security, Map<Book, BigDecimal>> collateralToAdd)
			throws TradistaBusinessException {
		return applyActionOnPersistedTrade(tradeId, ActionConstants.ALLOCATE, trade -> {
			if (collateralToAdd != null && !collateralToAdd.isEmpty()) {
				trade.setCollateralToAdd(collateralToAdd);
			}
		});
	}

	@Override
	public SpecificRepoTrade substitute(long tradeId, Map<Security, Map<Book, BigDecimal>> collateralToAdd,
			Map<Security, Map<Book, BigDecimal>> collateralToRemove) throws TradistaBusinessException {
		return applyActionOnPersistedTrade(tradeId, ActionConstants.SUBSTITUTE, trade -> {
			if (collateralToAdd != null && !collateralToAdd.isEmpty()) {
				trade.setCollateralToAdd(collateralToAdd);
			}
			if (collateralToRemove != null && !collateralToRemove.isEmpty()) {
				trade.setCollateralToRemove(collateralToRemove);
			}
		});
	}

	@FunctionalInterface
	private interface TradeActionPreparation {
		void prepare(SpecificRepoTrade trade) throws TradistaBusinessException;
	}

	private SpecificRepoTrade applyActionOnPersistedTrade(long tradeId, String action,
			TradeActionPreparation preparation) throws TradistaBusinessException {
		SpecificRepoTrade oldTrade = SpecificRepoTradeSQL.getTradeById(tradeId);
		if (oldTrade == null) {
			throw new TradistaBusinessException(String.format("The specific repo trade %s was not found.", tradeId));
		}
		SpecificRepoTrade trade = SpecificRepoTradeSQL.getTradeById(tradeId);
		if (preparation != null) {
			preparation.prepare(trade);
		}
		RepoTradeUtil.getAllocatedCollateral(trade);
		trade = workflowService.applyAction(trade, action);

		SpecificRepoTradeEvent event = new SpecificRepoTradeEvent();
		event.setOldTrade(oldTrade);
		event.setTrade(trade);
		event.setAppliedAction(action);
		SpecificRepoTradeSQL.saveSpecificRepoTrade(trade);
		messagingConfigurationService.publishEvent(event);
		return trade;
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