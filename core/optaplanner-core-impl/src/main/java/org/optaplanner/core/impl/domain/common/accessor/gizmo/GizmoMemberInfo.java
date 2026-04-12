package org.optaplanner.core.impl.domain.common.accessor.gizmo;

import java.lang.annotation.Annotation;

import org.optaplanner.core.impl.domain.common.accessor.MemberAccessorFactory.MemberAccessorType;

public final class GizmoMemberInfo {
    private final GizmoMemberDescriptor descriptor;
    private final Class<? extends Annotation> annotationClass;
    private final MemberAccessorType memberAccessorType;

    public GizmoMemberInfo(GizmoMemberDescriptor descriptor, Class<? extends Annotation> annotationClass,
            MemberAccessorType memberAccessorType) {
        this.descriptor = descriptor;
        this.annotationClass = annotationClass;
        this.memberAccessorType = memberAccessorType;
    }

    public GizmoMemberDescriptor getDescriptor() {
        return descriptor;
    }

    public Class<? extends Annotation> getAnnotationClass() {
        return annotationClass;
    }

    public MemberAccessorType getMemberAccessorType() {
        return memberAccessorType;
    }
}
