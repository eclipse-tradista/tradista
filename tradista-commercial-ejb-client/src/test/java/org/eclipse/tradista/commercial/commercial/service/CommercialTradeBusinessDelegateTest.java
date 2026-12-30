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

package org.eclipse.tradista.commercial.commercial.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.apache.commons.lang3.StringUtils;
import org.eclipse.tradista.commercial.commercial.model.CommercialTrade;
import org.eclipse.tradista.core.action.constants.ActionConstants;
import org.eclipse.tradista.core.common.exception.TradistaBusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CommercialTradeBusinessDelegateTest {

	@Mock
	private CommercialTradeService commercialTradeService;

	@Mock
	private CommercialTradeValidator validator;

	@InjectMocks
	private CommercialTradeBusinessDelegate businessDelegate;

	@Test
	void testSaveCommercialTradeCallsService() throws TradistaBusinessException {
		CommercialTrade trade = CommercialTrade.builder().build();
		doNothing().when(validator).validateTrade(trade);
		when(commercialTradeService.saveCommercialTrade(trade)).thenReturn(42L);

		long id = businessDelegate.saveCommercialTrade(trade);

		assertEquals(42L, id);
		verify(commercialTradeService).saveCommercialTrade(trade);
	}

	@Test
	void testApplyActionInvalidIdThrowsException() {
		assertThrows(TradistaBusinessException.class, () -> businessDelegate.applyAction(0, "CONFIRM_ORDER"));
		assertThrows(TradistaBusinessException.class, () -> businessDelegate.applyAction(-1, "CONFIRM_ORDER"));
	}

	@Test
	void testApplyActionBlankActionThrowsException() {
		assertThrows(TradistaBusinessException.class, () -> businessDelegate.applyAction(1L, null));
		assertThrows(TradistaBusinessException.class, () -> businessDelegate.applyAction(1L, StringUtils.EMPTY));
		assertThrows(TradistaBusinessException.class, () -> businessDelegate.applyAction(1L, "   "));
	}

	@Test
	void testApplyActionRejectsCreateAndUpdate() {
		assertThrows(TradistaBusinessException.class, () -> businessDelegate.applyAction(1L, ActionConstants.CREATE));
		assertThrows(TradistaBusinessException.class, () -> businessDelegate.applyAction(1L, ActionConstants.UPDATE));
	}

	@Test
	void testApplyActionCallsService() throws TradistaBusinessException {
		CommercialTrade expected = CommercialTrade.builder().build();
		when(commercialTradeService.applyAction(42L, "CONFIRM_ORDER")).thenReturn(expected);

		CommercialTrade result = businessDelegate.applyAction(42L, "CONFIRM_ORDER");

		assertEquals(expected, result);
		verify(commercialTradeService).applyAction(42L, "CONFIRM_ORDER");
	}

}