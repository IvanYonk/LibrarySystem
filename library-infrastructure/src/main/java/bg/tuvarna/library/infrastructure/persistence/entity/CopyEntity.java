package bg.tuvarna.library.infrastructure.persistence.entity;

import bg.tuvarna.library.domain.catalog.CopyCondition;
import bg.tuvarna.library.domain.catalog.CopyState;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/** JPA entity за таблица copies. {@code @Version} дава оптимистично заключване. */
@Entity
@Table(name = "copies")
public class CopyEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "book_id", nullable = false)
    private Long bookId;

    @Column(name = "inventory_number", nullable = false, unique = true, length = 30)
    private String inventoryNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "copy_state", nullable = false, length = 20)
    private CopyState state;

    @Enumerated(EnumType.STRING)
    @Column(name = "copy_condition", nullable = false, length = 20)
    private CopyCondition condition;

    @Version
    private long version;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getBookId() { return bookId; }
    public void setBookId(Long bookId) { this.bookId = bookId; }
    public String getInventoryNumber() { return inventoryNumber; }
    public void setInventoryNumber(String inventoryNumber) { this.inventoryNumber = inventoryNumber; }
    public CopyState getState() { return state; }
    public void setState(CopyState state) { this.state = state; }
    public CopyCondition getCondition() { return condition; }
    public void setCondition(CopyCondition condition) { this.condition = condition; }
    public long getVersion() { return version; }
}
