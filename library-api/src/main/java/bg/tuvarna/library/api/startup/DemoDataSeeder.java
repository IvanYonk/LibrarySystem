package bg.tuvarna.library.api.startup;

import bg.tuvarna.library.application.common.Actor;
import bg.tuvarna.library.application.dto.catalog.AddCopyRequest;
import bg.tuvarna.library.application.dto.catalog.BookDto;
import bg.tuvarna.library.application.dto.catalog.ConditionRequest;
import bg.tuvarna.library.application.dto.catalog.CreateBookRequest;
import bg.tuvarna.library.application.dto.lending.BorrowRequest;
import bg.tuvarna.library.application.dto.lending.LoanDto;
import bg.tuvarna.library.application.dto.registration.ApplyRequest;
import bg.tuvarna.library.application.port.BookRepository;
import bg.tuvarna.library.application.port.CopyRepository;
import bg.tuvarna.library.application.port.LoanRepository;
import bg.tuvarna.library.application.service.AccountService;
import bg.tuvarna.library.application.service.CatalogService;
import bg.tuvarna.library.application.service.LendingService;
import bg.tuvarna.library.application.service.RegistrationService;
import bg.tuvarna.library.domain.account.Account;
import bg.tuvarna.library.domain.account.Role;
import bg.tuvarna.library.domain.catalog.CopyCondition;
import bg.tuvarna.library.domain.lending.Loan;
import bg.tuvarna.library.domain.lending.LoanMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Component;

/**
 * Демонстрационни данни за защитата: служители, читатели, книги, заемания (едно просрочено),
 * архивиран и повреден екземпляр, чакащо заявление. Зарежда се само при празен каталог.
 * Данните минават през същите use case-и като в реалната работа.
 */
@Component
public class DemoDataSeeder {

    private static final Logger LOG = LogManager.getLogger(DemoDataSeeder.class);

    private final AccountService accounts;
    private final CatalogService catalog;
    private final LendingService lending;
    private final RegistrationService registrations;
    private final BookRepository books;
    private final CopyRepository copies;
    private final LoanRepository loans;
    private final Clock clock;

    public DemoDataSeeder(AccountService accounts, CatalogService catalog, LendingService lending,
                          RegistrationService registrations, BookRepository books, CopyRepository copies,
                          LoanRepository loans, Clock clock) {
        this.accounts = accounts;
        this.catalog = catalog;
        this.lending = lending;
        this.registrations = registrations;
        this.books = books;
        this.copies = copies;
        this.loans = loans;
        this.clock = clock;
    }

    private record DemoBook(String inventoryNumber, String title, String author, String genre, int year,
                            String description) {
    }

    private static final List<DemoBook> BOOKS = List.of(
        new DemoBook("INV-0001", "Под игото", "Иван Вазов", "Българска класика", 2012,
            "Роман за живота в малък български град и подготовката на Априлското въстание срещу османската власт."),
        new DemoBook("INV-0003", "Тютюн", "Димитър Димов", "Българска класика", 2009,
            "Семейна сага за хората от тютюневата индустрия в България между двете световни войни."),
        new DemoBook("INV-0004", "Железният светилник", "Димитър Талев", "Исторически роман", 1979,
            "Исторически роман за българското възраждане, борбата за църковна независимост и живота в Преспа."),
        new DemoBook("INV-0005", "1984", "Джордж Оруел", "Антиутопия", 2015,
            "Тоталитарна държава, всевиждащият Голям брат, контрол над мисълта и пренаписване на историята."),
        new DemoBook("INV-0007", "Прекрасният нов свят", "Олдъс Хъксли", "Антиутопия", 1981,
            "Общество на генетично създадени хора, контрол чрез удоволствие и загуба на свободата."),
        new DemoBook("INV-0008", "Малкият принц", "Антоан дьо Сент-Екзюпери", "Философска проза", 2016,
            "Философска приказка за приятелството, любовта и отговорността към онези, които обичаме."),
        new DemoBook("INV-0009", "Кратка история на времето", "Стивън Хокинг", "Научнопопулярна", 2010,
            "Космос, черни дупки, Големият взрив и природата на времето, обяснени за широката публика."),
        new DemoBook("INV-0010", "Sapiens: Кратка история на човечеството", "Ювал Ноа Харари", "История", 2018,
            "Историята на човечеството от каменната ера до днес: земеделие, империи, пари и наука."),
        new DemoBook("INV-0011", "Чистият код", "Робърт Мартин", "Технологии", 2019,
            "Принципи и практики за четим и поддържан софтуер: програмиране, тестове и рефакториране."),
        new DemoBook("INV-0013", "Хобитът", "Дж. Р. Р. Толкин", "Фентъзи", 2014,
            "Билбо Бегинс тръгва на приключение с джуджета и магьосника Гандалф, за да победят дракона Смог."),
        new DemoBook("INV-0014", "Хари Потър и философският камък", "Дж. К. Роулинг", "Фентъзи", 2020,
            "Момче открива, че е магьосник, и постъпва в училище за магия и вълшебство."),
        new DemoBook("INV-0015", "Дюн", "Франк Хърбърт", "Научна фантастика", 2021,
            "Пустинна планета, междузвездна империя и борба за най-ценния ресурс във вселената."),
        new DemoBook("INV-0016", "Марсианецът", "Анди Уиър", "Научна фантастика", 2015,
            "Астронавт остава сам на Марс и оцелява с помощта на науката и изобретателността си."),
        new DemoBook("INV-0017", "Убийство в Ориент Експрес", "Агата Кристи", "Криминален роман", 2017,
            "Детективът Еркюл Поаро разследва убийство във влак, заседнал в снега."),
        new DemoBook("INV-0018", "Приключенията на Шерлок Холмс", "Артър Конан Дойл", "Криминален роман", 1985,
            "Разкази за гениалния детектив, който разкрива престъпления по най-малките улики."),
        new DemoBook("INV-0019", "Изкуствен интелект: съвременен подход", "Стюарт Ръсел, Питър Норвиг", "Технологии", 2022,
            "Машинно обучение, невронни мрежи, търсене и интелигентни агенти.")
    );

    public void seedIfEmpty() {
        if (books.count() > 0) {
            return;
        }
        LocalDate today = LocalDate.now(clock);

        Account operator = accounts.register("Георги Петров", "operator@library.bg", "Operator123!", Role.OPERATOR, "demo");
        Account maria = accounts.register("Мария Иванова", "reader@library.bg", "Reader12345!", Role.READER, "demo");
        Account petar = accounts.register("Петър Георгиев", "petar@library.bg", "Reader12345!", Role.READER, "demo");
        Actor op = new Actor(operator.getId(), operator.getEmail(), operator.getRole());

        Map<String, Long> copyIds = new HashMap<>();
        for (DemoBook b : BOOKS) {
            BookDto book = catalog.addBook(op, new CreateBookRequest(b.inventoryNumber(), b.title(), b.author(),
                b.genre(), b.year(), b.description()));
            copyIds.put(b.inventoryNumber(), book.copies().getFirst().id());
        }
        // Втори екземпляри
        copyIds.put("INV-0002", catalog.addCopy(op, bookIdOf(copyIds.get("INV-0001")), new AddCopyRequest("INV-0002")).id());
        copyIds.put("INV-0006", catalog.addCopy(op, bookIdOf(copyIds.get("INV-0005")), new AddCopyRequest("INV-0006")).id());
        copyIds.put("INV-0012", catalog.addCopy(op, bookIdOf(copyIds.get("INV-0011")), new AddCopyRequest("INV-0012")).id());

        // Архивиран екземпляр (старо издание – само читалня) и повреден екземпляр (за бракуване)
        catalog.archiveCopy(op, copyIds.get("INV-0007"));
        catalog.updateCondition(op, copyIds.get("INV-0012"), new ConditionRequest(CopyCondition.DAMAGED));

        // Мария: активно заемане и вече върната книга
        lending.borrow(op, new BorrowRequest("INV-0013", maria.getId(), LoanMode.HOME));
        LoanDto returned = lending.borrow(op, new BorrowRequest("INV-0015", maria.getId(), LoanMode.HOME));
        lending.returnBook(op, returned.id(), new ConditionRequest(CopyCondition.GOOD));

        // Петър: просрочено заемане (взето преди 30 дни, срок преди 16 дни)
        loans.save(Loan.restore(null, copyIds.get("INV-0005"), petar.getId(), operator.getId(), LoanMode.HOME,
            today.minusDays(30), today.minusDays(16), null, null));

        // Чакащо заявление за профил
        registrations.apply(new ApplyRequest("Елена Стоянова", "elena.stoyanova@example.com", "0888 123 456",
            "Студентка съм в ТУ-Варна и искам да ползвам читалнята."));

        LOG.info("Demo data loaded: {} books, 3 demo accounts", BOOKS.size());
    }

    private Long bookIdOf(Long copyId) {
        return copies.findById(copyId).orElseThrow().getBookId();
    }
}
