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

package org.eclipse.tradista.security.gcrepo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.apache.commons.lang3.StringUtils;
import org.eclipse.tradista.core.action.constants.ActionConstants;
import org.eclipse.tradista.core.common.exception.TradistaBusinessException;
import org.eclipse.tradista.security.gcrepo.model.GCRepoTrade;
import org.eclipse.tradista.security.gcrepo.validator.GCRepoTradeValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GCRepoTradeBusinessDelegateTest {

	@Mock
	private GCRepoTradeService gcRepoTradeService;

	@Mock
	private GCRepoTradeValidator validator;

	@InjectMocks
	private GCRepoTradeBusinessDelegate businessDelegate;

	@Test
	void testSaveGCRepoTradeCallsService() throws TradistaBusinessException {
		GCRepoTrade trade = GCRepoTrade.create();
		doNothing().when(validator).validateTrade(trade);
		when(gcRepoTradeService.saveGCRepoTrade(trade)).thenReturn(7L);

		long id = businessDelegate.saveGCRepoTrade(trade);

		assertEquals(7L, id);
		verify(gcRepoTradeService).saveGCRepoTrade(trade);
	}

	@Test
	void testApplyActionInvalidIdThrowsException() {
		assertThrows(TradistaBusinessException.class, () -> businessDelegate.applyAction(0, "PRICE"));
		assertThrows(TradistaBusinessException.class, () -> businessDelegate.applyAction(-1, "PRICE"));
	}

	@Test
	void testApplyActionBlankActionThrowsException() {
		assertThrows(TradistaBusinessException.class, () -> businessDelegate.applyAction(1L, null));
		assertThrows(TradistaBusinessException.class, () -> businessDelegate.applyAction(1L, StringUtils.EMPTY));
		assertThrows(TradistaBusinessException.class, () -> businessDelegate.applyAction(1L, "   "));
	}

	@Test
	void testApplyActionRejectsReservedAndDedicatedActions() {
		assertThrows(TradistaBusinessException.class, () -> businessDelegate.applyAction(1L, ActionConstants.CREATE));
		assertThrows(TradistaBusinessException.class, () -> businessDelegate.applyAction(1L, ActionConstants.UPDATE));
		assertThrows(TradistaBusinessException.class,
				() -> businessDelegate.applyAction(1L, ActionConstants.PARTIALLY_TERMINATE));
		assertThrows(TradistaBusinessException.class, () -> businessDelegate.applyAction(1L, ActionConstants.ALLOCATE));
		assertThrows(TradistaBusinessException.class,
				() -> businessDelegate.applyAction(1L, ActionConstants.SUBSTITUTE));
	}

	@Test
	void testApplyActionCallsService() throws TradistaBusinessException {
		GCRepoTrade expected = GCRepoTrade.create();
		when(gcRepoTradeService.applyAction(7L, "PRICE")).thenReturn(expected);

		GCRepoTrade result = businessDelegate.applyAction(7L, "PRICE");

		assertEquals(expected, result);
		verify(gcRepoTradeService).applyAction(7L, "PRICE");
	}

}