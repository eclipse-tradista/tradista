package org.eclipse.tradista.security.specificrepo.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import org.apache.commons.lang3.StringUtils;
import org.eclipse.tradista.core.action.constants.ActionConstants;
import org.eclipse.tradista.core.book.model.Book;
import org.eclipse.tradista.core.common.exception.TradistaBusinessException;
import org.eclipse.tradista.core.common.servicelocator.TradistaServiceLocator;
import org.eclipse.tradista.core.common.util.SecurityUtil;
import org.eclipse.tradista.security.common.model.Security;
import org.eclipse.tradista.security.specificrepo.model.SpecificRepoTrade;
import org.eclipse.tradista.security.specificrepo.validator.SpecificRepoTradeValidator;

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

public class SpecificRepoTradeBusinessDelegate {

	private SpecificRepoTradeService specificRepoTradeService;

	private SpecificRepoTradeValidator validator;

	private static final String TRADE_ID_MUST_BE_POSITIVE = "The trade id must be positive.";

	public SpecificRepoTradeBusinessDelegate() {
		specificRepoTradeService = TradistaServiceLocator.getInstance().getSpecificRepoTradeService();
		validator = new SpecificRepoTradeValidator();
	}

	public long saveSpecificRepoTrade(SpecificRepoTrade trade) throws TradistaBusinessException {
		validator.validateTrade(trade);
		return SecurityUtil.runEx(() -> specificRepoTradeService.saveSpecificRepoTrade(trade));
	}

	/**
	 * @deprecated use {@link #saveSpecificRepoTrade(SpecificRepoTrade)} for
	 *             create/update, {@link #applyAction(long, String)} for workflow
	 *             transitions, or the dedicated methods
	 *             ({@link #partiallyTerminate}, {@link #allocate},
	 *             {@link #substitute}) instead.
	 */
	@Deprecated(forRemoval = true, since = "3.4.0")
	public long saveSpecificRepoTrade(SpecificRepoTrade trade, String action) throws TradistaBusinessException {
		if (StringUtils.isBlank(action)) {
			throw new TradistaBusinessException("The action is mandatory.");
		}
		if (ActionConstants.CREATE.equals(action) || ActionConstants.UPDATE.equals(action)) {
			return saveSpecificRepoTrade(trade);
		}
		if (trade == null || trade.getId() <= 0) {
			throw new TradistaBusinessException(TRADE_ID_MUST_BE_POSITIVE);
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

	public SpecificRepoTrade applyAction(long tradeId, String action) throws TradistaBusinessException {
		if (tradeId <= 0) {
			throw new TradistaBusinessException(TRADE_ID_MUST_BE_POSITIVE);
		}
		if (StringUtils.isBlank(action)) {
			throw new TradistaBusinessException("The action is mandatory.");
		}
		if (ActionConstants.CREATE.equals(action) || ActionConstants.UPDATE.equals(action)) {
			throw new TradistaBusinessException(
					String.format("Action '%s' must be performed via saveSpecificRepoTrade.", action));
		}
		if (ActionConstants.PARTIALLY_TERMINATE.equals(action) || ActionConstants.ALLOCATE.equals(action)
				|| ActionConstants.SUBSTITUTE.equals(action)) {
			throw new TradistaBusinessException(
					String.format("Action '%s' must be performed via its dedicated method.", action));
		}
		return SecurityUtil.runEx(() -> specificRepoTradeService.applyAction(tradeId, action));
	}

	public SpecificRepoTrade partiallyTerminate(long tradeId, LocalDate date, BigDecimal amount)
			throws TradistaBusinessException {
		if (tradeId <= 0) {
			throw new TradistaBusinessException(TRADE_ID_MUST_BE_POSITIVE);
		}
		if (date == null) {
			throw new TradistaBusinessException("The partial termination date is mandatory.");
		}
		if (amount == null || amount.signum() <= 0) {
			throw new TradistaBusinessException("The partial termination amount must be positive.");
		}
		return SecurityUtil.runEx(() -> specificRepoTradeService.partiallyTerminate(tradeId, date, amount));
	}

	public SpecificRepoTrade allocate(long tradeId, Map<Security, Map<Book, BigDecimal>> collateralToAdd)
			throws TradistaBusinessException {
		if (tradeId <= 0) {
			throw new TradistaBusinessException(TRADE_ID_MUST_BE_POSITIVE);
		}
		return SecurityUtil.runEx(() -> specificRepoTradeService.allocate(tradeId, collateralToAdd));
	}

	public SpecificRepoTrade substitute(long tradeId, Map<Security, Map<Book, BigDecimal>> collateralToAdd,
			Map<Security, Map<Book, BigDecimal>> collateralToRemove) throws TradistaBusinessException {
		if (tradeId <= 0) {
			throw new TradistaBusinessException(TRADE_ID_MUST_BE_POSITIVE);
		}
		return SecurityUtil
				.runEx(() -> specificRepoTradeService.substitute(tradeId, collateralToAdd, collateralToRemove));
	}

	public SpecificRepoTrade getSpecificRepoTradeById(long tradeId) throws TradistaBusinessException {
		if (tradeId <= 0) {
			throw new TradistaBusinessException(TRADE_ID_MUST_BE_POSITIVE);
		}
		return SecurityUtil.run(() -> specificRepoTradeService.getSpecificRepoTradeById(tradeId));
	}

	public Map<Security, Map<Book, BigDecimal>> getAllocatedCollateral(SpecificRepoTrade trade)
			throws TradistaBusinessException {
		if (trade == null) {
			throw new TradistaBusinessException("The trade is mandatory.");
		}
		return SecurityUtil.runEx(() -> specificRepoTradeService.getAllocatedCollateral(trade));
	}

}