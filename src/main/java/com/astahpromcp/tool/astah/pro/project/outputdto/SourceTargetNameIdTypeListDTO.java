package com.astahpromcp.tool.astah.pro.project.outputdto;

import com.astahpromcp.tool.astah.pro.common.outputdto.NameIdTypeDTO;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;

public record SourceTargetNameIdTypeListDTO(
    @JsonPropertyDescription("Classifiers that inherit from the specified classifier: the sources of the inheritance arrows that point at it.")
    List<NameIdTypeDTO> inheritanceSources,

    @JsonPropertyDescription("Classifiers that the specified classifier inherits from: the targets of its inheritance arrows.")
    List<NameIdTypeDTO> inheritanceTargets,

    @JsonPropertyDescription("Classifiers that realize the specified classifier: the sources of the realization arrows that point at it.")
    List<NameIdTypeDTO> realizationSources,

    @JsonPropertyDescription("Classifiers that the specified classifier realizes: the targets of its realization arrows.")
    List<NameIdTypeDTO> realizationTargets,

    @JsonPropertyDescription("Classifiers that reference the specified classifier through an association: the sources of the association arrows that point at it. An association with no navigability set at either end counts as a reference both ways.")
    List<NameIdTypeDTO> associationSources,

    @JsonPropertyDescription("Classifiers that the specified classifier references through an association: the targets of its association arrows. An association with no navigability set at either end counts as a reference both ways.")
    List<NameIdTypeDTO> associationTargets,

    @JsonPropertyDescription("Elements that depend on or use the specified classifier: the sources of the dependency and usage arrows that point at it. Besides classifiers, they can be named elements that are not classifiers, such as packages and ports; their type tells them apart.")
    List<NameIdTypeDTO> dependencySources,

    @JsonPropertyDescription("Elements that the specified classifier depends on or uses: the targets of its dependency and usage arrows. Besides classifiers, they can be named elements that are not classifiers, such as packages; their type tells them apart.")
    List<NameIdTypeDTO> dependencyTargets,

    @JsonPropertyDescription("Classifiers that use the specified classifier as a type: as the type of an attribute, a parameter, a port or a template parameter, or as the return type of an operation.")
    List<NameIdTypeDTO> typeUsageSources,

    @JsonPropertyDescription("Classifiers that the specified classifier uses as a type: as the type of an attribute, a parameter, a port or a template parameter, or as the return type of an operation.")
    List<NameIdTypeDTO> typeUsageTargets
) {
}
