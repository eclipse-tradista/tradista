package org.eclipse.tradista.core.common.persistence.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.apache.commons.lang3.StringUtils;

/********************************************************************************
 * Copyright (c) 2025 Olivier Asuncion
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

public final class Table {

	private final String name;

	private final String id;

	private final String alias;

	private final List<Field> fields;

	private final boolean sealed;

	public Table(String name) {
		this(name, null, false);
	}

	private Table(String name, String alias, boolean sealed) {
		if (StringUtils.isBlank(name)) {
			throw new IllegalArgumentException(String.format("the table name is mandatory.%n"));
		}
		if (sealed && StringUtils.isBlank(alias)) {
			throw new IllegalArgumentException("the table alias is mandatory.");
		}
		this.name = name;
		this.id = null;
		this.alias = alias;
		this.fields = new ArrayList<>();
		this.sealed = sealed;
	}

	/**
	 * @deprecated Use {@link #Table(String)} and {@link #addField(String)} instead
	 * @param name   the table name
	 * @param fields the table fields
	 */
	@Deprecated(forRemoval = true, since = "3.4.0")
	public Table(String name, Field[] fields) {
		if (StringUtils.isBlank(name)) {
			throw new IllegalArgumentException(String.format("the table name is mandatory.%n"));
		}
		this.fields = new ArrayList<>();
		if (fields != null) {
			for (Field f : fields) {
				f.setTable(this);
				this.fields.add(f);
			}
		}
		this.name = name;
		this.id = null;
		this.alias = null;
		this.sealed = true;
	}

	/**
	 * @deprecated Use {@link #Table(String)} and {@link #addField(String)} instead
	 * @param name   the table name
	 * @param id     the table id
	 * @param fields the table fields
	 */
	@Deprecated(forRemoval = true, since = "3.2.0")
	public Table(String name, String id, Field[] fields) {
		StringBuilder errMsg = new StringBuilder();
		if (StringUtils.isBlank(name)) {
			errMsg.append(String.format("the table name is mandatory.%n"));
		}
		if (StringUtils.isBlank(id)) {
			errMsg.append("the table id is mandatory.");
		}
		// When #Table(String, String) will be removed, a check on fields should be
		// added here.
		if (!errMsg.isEmpty()) {
			throw new IllegalArgumentException(errMsg.toString());
		}
		this.fields = new ArrayList<>();
		if (fields != null) {
			for (Field f : fields) {
				f.setTable(this);
				this.fields.add(f);
			}
		}
		this.name = name;
		this.id = id;
		this.alias = null;
		this.sealed = true;
	}

	/**
	 * @deprecated Use {@link #Table(String)} and {@link #addField(String)} instead
	 * @param name the table name
	 * @param id   the table id
	 */
	@Deprecated(forRemoval = true, since = "3.2.0")
	public Table(String name, String id) {
		this(name, id, null);
	}

	/**
	 * Creates and registers a {@link Field} bound to this table.
	 *
	 * @param fieldName the SQL column name
	 * @return the newly created {@link Field}
	 */
	public Field addField(String fieldName) {
		return addFieldInternal(fieldName, null);
	}

	/**
	 * Creates and registers a {@link Field} with a column alias bound to this
	 * table.
	 *
	 * @param fieldName  the SQL column name
	 * @param fieldAlias the SQL column alias
	 * @return the newly created {@link Field}
	 */
	public Field addField(String fieldName, String fieldAlias) {
		if (StringUtils.isBlank(fieldAlias)) {
			throw new IllegalArgumentException("the field alias is mandatory.");
		}
		return addFieldInternal(fieldName, fieldAlias);
	}

	private Field addFieldInternal(String fieldName, String fieldAlias) {
		if (sealed) {
			throw new IllegalStateException(
					String.format("Cannot add a field to sealed or aliased table %s.", getDeclaration()));
		}
		if (StringUtils.isBlank(fieldName)) {
			throw new IllegalArgumentException(String.format("name cannot be blank.%n"));
		}
		for (Field existing : fields) {
			if (existing.getName().equals(fieldName)) {
				throw new IllegalArgumentException(
						String.format("the field %s is already registered in table %s.", fieldName, name));
			}
		}
		Field field = new Field(this, fieldName, fieldAlias);
		fields.add(field);
		return field;
	}

	/**
	 * Creates an aliased copy of this table with cloned fields bound to the new
	 * aliased table instance, preserving existing field aliases.
	 *
	 * @param alias the SQL table alias
	 * @return a new aliased {@link Table}
	 */
	public Table as(String alias) {
		Table aliasedTable = new Table(name, alias, true);
		for (Field f : fields) {
			aliasedTable.fields.add(new Field(aliasedTable, f.getName(), f.getAlias()));
		}
		return aliasedTable;
	}

	/**
	 * Creates an aliased copy of this table with cloned fields bound to the new
	 * aliased table instance, prefixing each field's column alias with
	 * {@code columnAliasPrefix} to avoid ResultSet column collisions in self-joins.
	 *
	 * @param alias             the SQL table alias
	 * @param columnAliasPrefix the prefix applied to each field's name or alias
	 * @return a new aliased {@link Table}
	 */
	public Table as(String alias, String columnAliasPrefix) {
		StringBuilder errMsg = new StringBuilder();
		if (StringUtils.isBlank(alias)) {
			errMsg.append(String.format("the table alias is mandatory.%n"));
		}
		if (StringUtils.isBlank(columnAliasPrefix)) {
			errMsg.append("the column alias prefix is mandatory.");
		}
		if (!errMsg.isEmpty()) {
			throw new IllegalArgumentException(errMsg.toString());
		}
		Table aliasedTable = new Table(name, alias, true);
		for (Field f : fields) {
			aliasedTable.fields.add(new Field(aliasedTable, f.getName(), columnAliasPrefix + f.getNameOrAlias()));
		}
		return aliasedTable;
	}

	/**
	 * Returns the field of this table matching the given template field's column
	 * name. Useful to resolve a field on an aliased table derived via
	 * {@link #as(String)} or {@link #as(String, String)}.
	 *
	 * @param template the field from the base (or same-named) table
	 * @return the corresponding {@link Field} bound to this table
	 */
	public Field field(Field template) {
		if (template == null) {
			throw new IllegalArgumentException("the template field is mandatory.");
		}
		if (template.getTable() != null && !name.equals(template.getTable().getName())) {
			throw new IllegalArgumentException(String.format("the field %s belongs to table %s, not %s.",
					template.getName(), template.getTable().getName(), name));
		}
		return field(template.getName());
	}

	/**
	 * Returns the field of this table with the given column name.
	 *
	 * @param fieldName the SQL column name
	 * @return the corresponding {@link Field} bound to this table
	 */
	public Field field(String fieldName) {
		if (StringUtils.isBlank(fieldName)) {
			throw new IllegalArgumentException("the field name is mandatory.");
		}
		for (Field f : fields) {
			if (f.getName().equals(fieldName)) {
				return f;
			}
		}
		throw new IllegalArgumentException(String.format("the field %s was not found in table %s.", fieldName, name));
	}

	public Field[] getFields() {
		return fields.toArray(Field[]::new);
	}

	/**
	 * @deprecated table ids won't be used anymore
	 * @return the table id field
	 */
	@Deprecated(forRemoval = true, since = "3.2.0")
	public String id() {
		return id;
	}

	/**
	 * @deprecated use {@link #getName()} instead
	 * @return the table name
	 */
	@Deprecated(forRemoval = true, since = "3.2.0")
	public String name() {
		return name;
	}

	public String getAlias() {
		return alias;
	}

	public String getName() {
		return name;
	}

	/**
	 * Returns the SQL reference to use for qualifying fields (the alias if defined,
	 * otherwise the table name).
	 */
	public String getReference() {
		return alias != null ? alias : name;
	}

	/**
	 * Returns the SQL table declaration for FROM / JOIN clauses (including alias if
	 * defined).
	 */
	public String getDeclaration() {
		return alias != null ? name + StringUtils.SPACE + alias : name;
	}

	@Override
	public int hashCode() {
		return Objects.hash(name, alias);
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (obj == null)
			return false;
		if (getClass() != obj.getClass())
			return false;
		Table other = (Table) obj;
		return Objects.equals(name, other.name) && Objects.equals(alias, other.alias);
	}

	@Override
	public String toString() {
		return name;
	}
}