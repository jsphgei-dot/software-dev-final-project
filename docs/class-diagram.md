# Class diagram

```mermaid
classDiagram
    direction LR

    class Application
    class AppCompatActivity
    class Fragment
    class RoomDatabase

    class DownloadiumApp {
        +LinkRepository linkRepository
        +onCreate()
    }

    class MainActivity {
        -ActivityMainBinding binding
        +onCreate(savedInstanceState: Bundle?)
    }

    class HomeFragment {
        -FragmentHomeBinding? _binding
        -FragmentHomeBinding binding
        +onCreateView(inflater, container, savedInstanceState) View
        +onDestroyView()
    }

    class DashboardFragment {
        -FragmentDashboardBinding? _binding
        -FragmentDashboardBinding binding
        +onCreateView(inflater, container, savedInstanceState) View
        +onDestroyView()
    }

    class AppDatabase {
        <<abstract>>
        +linkDao()* LinkDao
    }

    class LinkDao {
        <<interface>>
        +getAll() LiveData~List~Link~~
        +insert(link: Link)
    }

    class LinkRepository {
        -LinkDao dao
        +LiveData~List~Link~~ links
        +add(url: String)
    }

    class Link {
        <<entity>>
        +Long id
        +String url
        +Long addedAt
    }

    Application <|-- DownloadiumApp
    AppCompatActivity <|-- MainActivity
    Fragment <|-- HomeFragment
    Fragment <|-- DashboardFragment
    RoomDatabase <|-- AppDatabase

    DownloadiumApp *-- LinkRepository : creates
    DownloadiumApp ..> AppDatabase : builds
    AppDatabase ..> LinkDao : provides
    LinkRepository o-- LinkDao : dao
    LinkRepository ..> Link
    LinkDao ..> Link
    MainActivity ..> HomeFragment : nav host
    MainActivity ..> DashboardFragment : nav host
```
