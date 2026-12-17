package org.eclipse.tradista.core.mapping.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.common.test.TradistaTestUtil;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.mapping.model.InterfaceMappingSet;
import org.eclipse.tradista.core.mapping.model.MappingType;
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

class MappingSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension
			.withScripts("LEGAL_ENTITY.sql", "INTERFACE_MAPPING_SET.sql", "MAPPING.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	private LegalEntity po;

	@BeforeEach
	void clearData() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM MAPPING",
				"DELETE FROM INTERFACE_MAPPING_SET", "DELETE FROM LEGAL_ENTITY");
		po = TradistaTestUtil.createProcessingOrg();
		LegalEntitySQL.saveLegalEntity(po);
	}

	@Test
	void testSaveAndGetMappingAndOriginalValues() {
		InterfaceMappingSet ims = new InterfaceMappingSet("SWIFT", MappingType.LegalEntity,
				InterfaceMappingSet.Direction.INCOMING, po);
		ims.addMapping("BIC_BNP", "BNP");
		long id = MappingSQL.saveInterfaceMappingSet(ims);
		assertTrue(id > 0);

		assertEquals("BNP", MappingSQL.getMappingValue("SWIFT", MappingType.LegalEntity,
				InterfaceMappingSet.Direction.INCOMING, "BIC_BNP", po.getId()));
		assertEquals("BIC_BNP", MappingSQL.getOriginalValue("SWIFT", MappingType.LegalEntity,
				InterfaceMappingSet.Direction.INCOMING, "BNP", po.getId()));
	}

	@Test
	void testGetAndUpdateInterfaceMappingSet() {
		InterfaceMappingSet ims = new InterfaceMappingSet("SWIFT", MappingType.LegalEntity,
				InterfaceMappingSet.Direction.INCOMING, po);
		ims.addMapping("BIC_BNP", "BNP");
		MappingSQL.saveInterfaceMappingSet(ims);

		InterfaceMappingSet loaded = MappingSQL.getInterfaceMappingSet("SWIFT", MappingType.LegalEntity,
				InterfaceMappingSet.Direction.INCOMING, po.getId());
		assertNotNull(loaded);
		assertEquals(1, loaded.getMappings().size());

		loaded.addMapping("BIC_SOC", "SG");
		MappingSQL.saveInterfaceMappingSet(loaded);
		assertEquals("SG", MappingSQL.getMappingValue("SWIFT", MappingType.LegalEntity,
				InterfaceMappingSet.Direction.INCOMING, "BIC_SOC", po.getId()));
	}

}