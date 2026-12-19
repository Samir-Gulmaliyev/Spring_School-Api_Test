package az.iktex.organization.structure.testders.entity.converter;

import az.iktex.organization.structure.testders.enums.Role;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class RoleConverter implements AttributeConverter<Role, Integer> {

    @Override
    public Integer convertToDatabaseColumn(Role attribute) {
        return attribute == null ? null : attribute.getDbCode();
    }

    @Override
    public Role convertToEntityAttribute(Integer dbData) {
        return dbData == null ? null : Role.findByDbCode(dbData);
    }
}
