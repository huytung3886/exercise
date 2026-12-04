package vn.training.common.base;

import java.util.Map;
import org.hibernate.boot.model.naming.Identifier;
import org.hibernate.boot.model.relational.QualifiedName;
import org.hibernate.boot.model.relational.QualifiedSequenceName;
import org.hibernate.engine.jdbc.env.spi.JdbcEnvironment;
import org.hibernate.id.PersistentIdentifierGenerator;
import org.hibernate.id.enhanced.StandardNamingStrategy;
import org.hibernate.service.ServiceRegistry;

// Tên sequence = <tên bảng>_seq, entity không phải khai @SequenceGenerator.
// Bật bằng hibernate.id.db_structure_naming_strategy trong application.yml
public class TableSequenceNamingStrategy extends StandardNamingStrategy {

    @Override
    public QualifiedName determineSequenceName(
            Identifier catalogName,
            Identifier schemaName,
            Map<?, ?> configValues,
            ServiceRegistry serviceRegistry) {
        Object table = configValues.get(PersistentIdentifierGenerator.TABLE);
        JdbcEnvironment jdbc = serviceRegistry.getService(JdbcEnvironment.class);
        if (table instanceof String tableName && !tableName.isBlank() && jdbc != null) {
            Identifier sequence = jdbc.getIdentifierHelper().toIdentifier(tableName + "_seq");
            return new QualifiedSequenceName(catalogName, schemaName, sequence);
        }
        return super.determineSequenceName(catalogName, schemaName, configValues, serviceRegistry);
    }
}
