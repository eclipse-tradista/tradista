package org.eclipse.tradista.core.pricing.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.util.Map;
import java.util.Set;

import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.marketdata.model.QuoteSet;
import org.eclipse.tradista.core.marketdata.persistence.QuoteSetSQL;
import org.eclipse.tradista.core.pricing.pricer.PricingParameter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.mockito.MockedStatic;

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

class PricingParameterSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension
			.withScripts("LEGAL_ENTITY.sql", "CALENDAR.sql", "CURRENCY.sql", "INDEX.sql", "QUOTE_SET.sql", "CURVE.sql",
					"INTEREST_RATE_CURVE.sql", "FX_CURVE.sql", "PRICING_PARAMETER.sql", "PRICING_PARAMETER_VALUE.sql",
					"PRICING_PARAMETER_INDEX_CURVE.sql", "PRICING_PARAMETER_DISCOUNT_CURVE.sql",
					"PRICING_PARAMETER_FX_CURVE.sql", "PRICING_PARAMETER_CUSTOM_PRICER.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	@Test
	void testSaveGetAndDeletePricingParameter() {
		LegalEntity po = new LegalEntity("PO_PP");
		po.setLongName("PO Pricing Param");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		long poId = LegalEntitySQL.saveLegalEntity(po);
		po.setId(poId);

		QuoteSet qs = new QuoteSet("QS_PP", po);
		long qsId = QuoteSetSQL.saveQuoteSet(qs);
		qs.setId(qsId);

		PricingParameter pp = new PricingParameter("PP_DEFAULT", po);
		pp.setQuoteSet(qs);
		pp.setParams(Map.of("discounting", "true"));
		pp.setCustomPricers(Map.of("Bond", "CustomBondPricer"));

		long ppId = PricingParameterSQL.savePricingParameter(pp);
		assertTrue(ppId > 0);

		PricingParameter byId = PricingParameterSQL.getPricingParameterById(ppId);
		assertNotNull(byId);
		assertEquals("PP_DEFAULT", byId.getName());
		assertEquals("true", byId.getParams().get("discounting"));
		assertEquals("CustomBondPricer", byId.getCustomPricers().get("Bond"));

		PricingParameter byName = PricingParameterSQL.getPricingParameterByNameAndPoId("PP_DEFAULT", poId);
		assertNotNull(byName);
		assertEquals(ppId, byName.getId());

		assertEquals(1, PricingParameterSQL.getAllPricingParameters().size());
		assertEquals(1, PricingParameterSQL.getPricingParametersByPoId(poId).size());
		Set<String> byQs = PricingParameterSQL.getPricingParametersSetByQuoteSetId(qsId);
		assertNotNull(byQs);
		assertTrue(byQs.contains("PP_DEFAULT"));

		pp.setParams(Map.of("discounting", "false"));
		PricingParameterSQL.savePricingParameter(pp);
		assertEquals("false", PricingParameterSQL.getPricingParameterById(ppId).getParams().get("discounting"));

		assertTrue(PricingParameterSQL.deletePricingParameter(ppId));
		assertNull(PricingParameterSQL.getPricingParameterById(ppId));
	}

}