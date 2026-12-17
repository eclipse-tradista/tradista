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
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.common.test.TradistaTestUtil;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.marketdata.model.QuoteSet;
import org.eclipse.tradista.core.marketdata.persistence.QuoteSetSQL;
import org.eclipse.tradista.core.pricing.pricer.PricingParameter;
import org.junit.jupiter.api.BeforeEach;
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

	@BeforeEach
	void cleanTables() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM PRICING_PARAMETER_CUSTOM_PRICER",
				"DELETE FROM PRICING_PARAMETER_FX_CURVE", "DELETE FROM PRICING_PARAMETER_DISCOUNT_CURVE",
				"DELETE FROM PRICING_PARAMETER_INDEX_CURVE", "DELETE FROM PRICING_PARAMETER_VALUE",
				"DELETE FROM PRICING_PARAMETER", "DELETE FROM QUOTE_SET", "DELETE FROM LEGAL_ENTITY");
	}

	@Test
	void testSaveAndGetPricingParameter() {
		PricingParameter pp = createAndSavePricingParameter("PP_1");

		PricingParameter byId = PricingParameterSQL.getPricingParameterById(pp.getId());
		assertNotNull(byId);
		assertEquals("PricingParameter", byId.getName());
		assertEquals("true", byId.getParams().get("discounting"));
		assertEquals("CustomBondPricer", byId.getCustomPricers().get("Bond"));

		PricingParameter byName = PricingParameterSQL.getPricingParameterByNameAndPoId("PricingParameter",
				pp.getProcessingOrg().getId());
		assertNotNull(byName);
		assertEquals(pp.getId(), byName.getId());
	}

	@Test
	void testGetAllAndFilteredPricingParameters() {
		PricingParameter pp = createAndSavePricingParameter("PP_2");

		assertEquals(1, PricingParameterSQL.getAllPricingParameters().size());
		assertEquals(1, PricingParameterSQL.getPricingParametersByPoId(pp.getProcessingOrg().getId()).size());
		Set<String> byQs = PricingParameterSQL.getPricingParametersSetByQuoteSetId(pp.getQuoteSet().getId());
		assertNotNull(byQs);
		assertTrue(byQs.contains("PricingParameter"));
	}

	@Test
	void testUpdateAndDeletePricingParameter() {
		PricingParameter pp = createAndSavePricingParameter("PP_3");

		pp.setParams(Map.of("discounting", "false"));
		PricingParameterSQL.savePricingParameter(pp);
		assertEquals("false", PricingParameterSQL.getPricingParameterById(pp.getId()).getParams().get("discounting"));

		assertTrue(PricingParameterSQL.deletePricingParameter(pp.getId()));
		assertNull(PricingParameterSQL.getPricingParameterById(pp.getId()));
	}

	private PricingParameter createAndSavePricingParameter(String name) {
		LegalEntity po = TradistaTestUtil.createProcessingOrg();
		po.setId(LegalEntitySQL.saveLegalEntity(po));

		QuoteSet qs = new QuoteSet("QS_" + name, po);
		qs.setId(QuoteSetSQL.saveQuoteSet(qs));

		PricingParameter pp = TradistaTestUtil.createPricingParameter(po);
		pp.setQuoteSet(qs);
		pp.setParams(Map.of("discounting", "true"));
		pp.setCustomPricers(Map.of("Bond", "CustomBondPricer"));
		long ppId = PricingParameterSQL.savePricingParameter(pp);
		assertTrue(ppId > 0);
		return pp;
	}

}