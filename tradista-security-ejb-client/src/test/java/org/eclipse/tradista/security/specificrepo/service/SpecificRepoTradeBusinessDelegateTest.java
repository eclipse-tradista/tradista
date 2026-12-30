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

package org.eclipse.tradista.security.specificrepo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.apache.commons.lang3.StringUtils;
import org.eclipse.tradista.core.action.constants.ActionConstants;
import org.eclipse.tradista.core.common.exception.TradistaBusinessException;
import org.eclipse.tradista.security.specificrepo.model.SpecificRepoTrade;
import org.eclipse.tradista.security.specificrepo.validator.SpecificRepoTradeValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SpecificRepoTradeBusinessDelegateTest {

	@Mock
	private SpecificRepoTradeService specificRepoTradeService;

	@Mock
	private SpecificRepoTradeValidator validator;

	@InjectMocks
	private SpecificRepoTradeBusinessDelegate businessDelegate;

	@Test
	void testSaveSpecificRepoTradeCallsService() throws TradistaBusinessException {
		SpecificRepoTrade trade = SpecificRepoTrade.create();
		doNothing().when(validator).validateTrade(trade);
		when(specificRepoTradeService.saveSpecificRepoTrade(trade)).thenReturn(9L);

		long id = businessDelegate.saveSpecificRepoTrade(trade);

		assertEquals(9L, id);
		verify(specificRepoTradeService).saveSpecificRepoTrade(trade);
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
		SpecificRepoTrade expected = SpecificRepoTrade.create();
		when(specificRepoTradeService.applyAction(9L, "PRICE")).thenReturn(expected);

		SpecificRepoTrade result = businessDelegate.applyAction(9L, "PRICE");

		assertEquals(expected, result);
		verify(specificRepoTradeService).applyAction(9L, "PRICE");
	}

}