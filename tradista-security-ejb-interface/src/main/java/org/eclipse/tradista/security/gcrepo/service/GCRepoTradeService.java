package org.eclipse.tradista.security.gcrepo.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import org.eclipse.tradista.core.book.model.Book;
import org.eclipse.tradista.core.common.exception.TradistaBusinessException;
import org.eclipse.tradista.security.common.model.Security;
import org.eclipse.tradista.security.gcrepo.model.GCRepoTrade;

import jakarta.ejb.Remote;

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

@Remote
public interface GCRepoTradeService {

	long saveGCRepoTrade(GCRepoTrade trade) throws TradistaBusinessException;

	/**
	 * @deprecated use {@link #saveGCRepoTrade(GCRepoTrade)} for create/update,
	 *             {@link #applyAction(long, String)} for workflow transitions, or
	 *             the dedicated methods ({@link #partiallyTerminate},
	 *             {@link #allocate}, {@link #substitute}) instead.
	 */
	@Deprecated(forRemoval = true, since = "3.4.0")
	long saveGCRepoTrade(GCRepoTrade trade, String action) throws TradistaBusinessException;

	GCRepoTrade applyAction(long tradeId, String action) throws TradistaBusinessException;

	GCRepoTrade partiallyTerminate(long tradeId, LocalDate date, BigDecimal amount) throws TradistaBusinessException;

	GCRepoTrade allocate(long tradeId, Map<Security, Map<Book, BigDecimal>> collateralToAdd)
			throws TradistaBusinessException;

	GCRepoTrade substitute(long tradeId, Map<Security, Map<Book, BigDecimal>> collateralToAdd,
			Map<Security, Map<Book, BigDecimal>> collateralToRemove) throws TradistaBusinessException;

	GCRepoTrade getGCRepoTradeById(long id);

	Map<Security, Map<Book, BigDecimal>> getAllocatedCollateral(GCRepoTrade trade) throws TradistaBusinessException;

}