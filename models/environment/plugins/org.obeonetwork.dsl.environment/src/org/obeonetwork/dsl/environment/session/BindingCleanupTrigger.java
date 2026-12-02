/*******************************************************************************
 * Copyright (c) 2008, 2026 Obeo.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * Contributors:
 *     Obeo - initial API and implementation
 *******************************************************************************/
package org.obeonetwork.dsl.environment.session;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.transaction.NotificationFilter;
import org.eclipse.emf.transaction.RecordingCommand;
import org.eclipse.emf.transaction.TransactionalEditingDomain;
import org.eclipse.sirius.business.api.session.ModelChangeTrigger;
import org.eclipse.sirius.business.api.session.Session;
import org.eclipse.sirius.ext.base.Option;
import org.eclipse.sirius.ext.base.Options;
import org.obeonetwork.dsl.environment.BindingElement;
import org.obeonetwork.dsl.environment.BindingInfo;
import org.obeonetwork.dsl.environment.BindingReference;
import org.obeonetwork.dsl.environment.BoundableElement;
import org.obeonetwork.dsl.environment.EnvironmentPackage;
import org.obeonetwork.dsl.environment.util.BindingCleanupService;

/**
 * Cleans bindings when their bound elements are removed during a transaction.
 * One instance is attached to each session resource set so that library imports
 * can suspend cleanup in that session without affecting other open sessions.
 */
public class BindingCleanupTrigger extends AdapterImpl implements ModelChangeTrigger {

	private static final NotificationFilter BINDING_CHANGES = NotificationFilter
			.createFeatureFilter(EnvironmentPackage.Literals.BINDING_INFO__LEFT)
			.or(NotificationFilter.createFeatureFilter(EnvironmentPackage.Literals.BINDING_INFO__RIGHT))
			.or(NotificationFilter.createFeatureFilter(EnvironmentPackage.Literals.BINDING_ELEMENT__BOUND_ELEMENT))
			.or(NotificationFilter.createFeatureFilter(EnvironmentPackage.Literals.BINDING_ELEMENT__PATH_REFERENCES))
			.and(NotificationFilter.createEventTypeFilter(Notification.SET)
					.or(NotificationFilter.createEventTypeFilter(Notification.UNSET))
					.or(NotificationFilter.createEventTypeFilter(Notification.REMOVE))
					.or(NotificationFilter.createEventTypeFilter(Notification.REMOVE_MANY)));

	private final TransactionalEditingDomain domain;

	private boolean enabled = true;

	private BindingCleanupTrigger(TransactionalEditingDomain domain) {
		this.domain = domain;
	}

	public static void install(Session session) {
		if (find(session) == null) {
			BindingCleanupTrigger trigger = new BindingCleanupTrigger(session.getTransactionalEditingDomain());
			trigger.domain.getResourceSet().eAdapters().add(trigger);
			session.getEventBroker().addLocalTrigger(BINDING_CHANGES, trigger);
		}
	}

	public static void uninstall(Session session) {
		BindingCleanupTrigger trigger = find(session);
		if (trigger != null) {
			session.getEventBroker().removeLocalTrigger(trigger);
			trigger.domain.getResourceSet().eAdapters().remove(trigger);
		}
	}

	/**
	 * Enables or suspends cleanup for this session only. Returns the previous
	 * state, to be restored in a finally block, including for nested suspensions.
	 * If no trigger is installed, this is a no-op and returns false.
	 */
	public static boolean setEnabled(Session session, boolean enabled) {
		BindingCleanupTrigger trigger = find(session);
		if (trigger == null) {
			return false;
		}
		boolean previouslyEnabled = trigger.enabled;
		trigger.enabled = enabled;
		return previouslyEnabled;
	}

	private static BindingCleanupTrigger find(Session session) {
		return (BindingCleanupTrigger) EcoreUtil.getExistingAdapter(
				session.getTransactionalEditingDomain().getResourceSet(), BindingCleanupTrigger.class);
	}

	@Override
	public boolean isAdapterForType(Object type) {
		return type == BindingCleanupTrigger.class;
	}

	@Override
	public Option<Command> localChangesAboutToCommit(Collection<Notification> notifications) {
		if (!enabled) {
			return Options.newNone();
		}
		Set<BindingInfo> bindingInfosToRemove = new LinkedHashSet<>();
		Set<BindingReference> bindingReferencesToRemove = new LinkedHashSet<>();
		for (Notification notification : notifications) {
			Object feature = notification.getFeature();
			Object notifier = notification.getNotifier();
			if (notifier instanceof BindingInfo bindingInfo
					&& (feature == EnvironmentPackage.Literals.BINDING_INFO__LEFT
							|| feature == EnvironmentPackage.Literals.BINDING_INFO__RIGHT)
					&& hasLostBoundElement(notification)) {
				bindingInfosToRemove.add(bindingInfo);
			} else if (notifier instanceof BindingElement bindingElement
					&& ((feature == EnvironmentPackage.Literals.BINDING_ELEMENT__BOUND_ELEMENT
							&& hasLostBoundElement(notification))
							|| (feature == EnvironmentPackage.Literals.BINDING_ELEMENT__PATH_REFERENCES
									&& hasLostDeletedPathElement(notification)))) {
				bindingReferencesToRemove.addAll(bindingElement.getReferencedBy());
			}
		}
		if (bindingInfosToRemove.isEmpty() && bindingReferencesToRemove.isEmpty()) {
			return Options.newNone();
		}
		return Options.newSome(new RecordingCommand(domain, "Clean bindings to removed elements") {
			@Override
			protected void doExecute() {
				// Removing a binding info also removes its contained binding references.
				for (BindingInfo bindingInfo : bindingInfosToRemove) {
					if (bindingInfo.eResource() != null) {
						BindingCleanupService.removeBindingInfo(bindingInfo);
					}
				}
				for (BindingReference bindingReference : bindingReferencesToRemove) {
					if (bindingReference.eResource() != null) {
						BindingCleanupService.removeBindingReference(bindingReference);
					}
				}
			}
		});
	}

	/**
	 * Inspect the final value without resolving proxies: a reference cleared and
	 * reassigned during the same transaction must preserve its binding.
	 */
	private boolean hasLostBoundElement(Notification notification) {
		return notification.getOldValue() instanceof BoundableElement
				&& ((EObject) notification.getNotifier()).eGet(
						(EStructuralFeature) notification.getFeature(), false) == null;
	}

	/**
	 * Distinguish deletion from an intentional edit of a path. A removed path
	 * element is deleted only if it is still detached at the end of the transaction.
	 */
	private boolean hasLostDeletedPathElement(Notification notification) {
		if (notification.getEventType() == Notification.REMOVE) {
			return isDeletedElement(notification.getOldValue());
		}
		if (notification.getEventType() == Notification.REMOVE_MANY
				&& notification.getOldValue() instanceof Collection<?> removedElements) {
			return removedElements.stream().anyMatch(this::isDeletedElement);
		}
		return false;
	}

	private boolean isDeletedElement(Object object) {
		return object instanceof BoundableElement element && element.eResource() == null;
	}

	@Override
	public int priority() {
		return 1;
	}
}
