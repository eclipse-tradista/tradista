package org.eclipse.tradista.core.importer.workflow.process;

import org.eclipse.tradista.core.importer.service.ImporterBusinessDelegate;
import org.eclipse.tradista.core.message.model.IncomingMessage;
import org.eclipse.tradista.core.workflow.model.mapping.WorkflowObjectAdapter;

import finance.tradista.flow.model.Process;
import jakarta.persistence.Entity;
import jakarta.persistence.Transient;

@Entity
public class MapIncomingMessage extends Process<WorkflowObjectAdapter<IncomingMessage>> {

	private static final long serialVersionUID = 8845899160138325978L;

	@Transient
	private transient ImporterBusinessDelegate importerBusinessDelegate;

	public MapIncomingMessage() {
		importerBusinessDelegate = new ImporterBusinessDelegate();
		setTask(adapter -> adapter.setObject(importerBusinessDelegate.mapIncomingMessage(adapter.getObject())));
	}

}