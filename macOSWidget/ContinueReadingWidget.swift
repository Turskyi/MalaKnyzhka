import SwiftUI
import WidgetKit

private let appGroupIdentifier = "group.com.turskyi.malaknyzhka"

private struct ReadingData: Decodable {
    let pageNumber: Int
    let excerpt: String
    let randomVerses: [RandomVerseData]?
}

private struct RandomVerseData: Decodable {
    let pageNumber: Int
    let snippet: String
}

private struct ReadingEntry: TimelineEntry {
    let date: Date
    let pageNumber: Int
    let excerpt: String
    let hasReadingData: Bool
}

private struct ReadingProvider: TimelineProvider {
    func placeholder(in context: Context) -> ReadingEntry {
        ReadingEntry(
            date: .now,
            pageNumber: 1,
            excerpt: "Open the app to start reading.",
            hasReadingData: false
        )
    }

    func getSnapshot(in context: Context, completion: @escaping (ReadingEntry) -> Void) {
        completion(makeEntry())
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<ReadingEntry>) -> Void) {
        let entry = makeEntry()
        completion(
            Timeline(
                entries: [entry],
                policy: .after(Date.now.addingTimeInterval(60 * 30))
            )
        )
    }

    private func makeEntry() -> ReadingEntry {
        guard
            let container = FileManager.default.containerURL(
                forSecurityApplicationGroupIdentifier: appGroupIdentifier
            ),
            let data = try? Data(contentsOf: container.appendingPathComponent("continue-reading.json")),
            let readingData = try? JSONDecoder().decode(ReadingData.self, from: data)
        else {
            return ReadingEntry(
                date: .now,
                pageNumber: 1,
                excerpt: "Open the app to start reading.",
                hasReadingData: false
            )
        }

        return ReadingEntry(
            date: .now,
            pageNumber: readingData.pageNumber,
            excerpt: readingData.excerpt,
            hasReadingData: true
        )
    }
}

private struct ContinueReadingWidgetView: View {
    @Environment(\.widgetFamily) private var family
    let entry: ReadingEntry

    private var isUkrainian: Bool {
        Locale.current.language.languageCode?.identifier == "uk"
    }

    private var maxLines: Int {
        switch family {
        case .systemSmall: 4
        case .systemLarge: 12
        default: 6
        }
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(isUkrainian ? "Продовжити читання" : "Continue Reading")
                .font(.headline)
                .foregroundStyle(Color(red: 27 / 255.0, green: 54 / 255.0, blue: 93 / 255.0))

            Divider()

            if entry.hasReadingData {
                Text(isUkrainian ? "Сторінка \(entry.pageNumber)" : "Page \(entry.pageNumber)")
                    .font(.subheadline.bold())
                Text(entry.excerpt)
                    .font(.body)
                    .lineLimit(maxLines)
            } else {
                Text(isUkrainian ? "Відкрийте додаток, щоб почати читати." : entry.excerpt)
                    .font(.body)
                    .lineLimit(maxLines)
            }

            Spacer(minLength: 0)
        }
        .padding()
        .containerBackground(for: .widget) {
            Color(red: 244 / 255.0, green: 245 / 255.0, blue: 247 / 255.0)
        }
        .widgetURL(URL(string: "malaknyzhka://book"))
    }
}

@main
struct MalaKnyzhkaWidgetBundle: WidgetBundle {
    var body: some Widget {
        ContinueReadingWidget()
        RandomVerseWidget()
    }
}

private struct ContinueReadingWidget: Widget {
    let kind = "ContinueReadingWidget"

    private var isUkrainian: Bool {
        Locale.current.language.languageCode?.identifier == "uk"
    }

    var body: some WidgetConfiguration {
        StaticConfiguration(kind: kind, provider: ReadingProvider()) { entry in
            ContinueReadingWidgetView(entry: entry)
        }
        .configurationDisplayName(isUkrainian ? "Продовжити читання" : "Continue Reading")
        .description(
            isUkrainian
                ? "Швидко повертайтеся до останньої відкритої сторінки."
                : "Quickly return to your last opened page."
        )
        .supportedFamilies([.systemSmall, .systemMedium, .systemLarge])
    }
}

private struct RandomVerseEntry: TimelineEntry {
    let date: Date
    let pageNumber: Int
    let snippet: String
}

private struct RandomVerseProvider: TimelineProvider {
    func placeholder(in context: Context) -> RandomVerseEntry {
        RandomVerseEntry(
            date: .now,
            pageNumber: 1,
            snippet: "Реве та стогне Дніпр широкий..."
        )
    }

    func getSnapshot(in context: Context, completion: @escaping (RandomVerseEntry) -> Void) {
        completion(makeEntry())
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<RandomVerseEntry>) -> Void) {
        let entry = makeEntry()
        completion(
            Timeline(
                entries: [entry],
                policy: .after(nextRefreshDate())
            )
        )
    }

    private func makeEntry() -> RandomVerseEntry {
        guard
            let container = FileManager.default.containerURL(
                forSecurityApplicationGroupIdentifier: appGroupIdentifier
            ),
            let data = try? Data(contentsOf: container.appendingPathComponent("continue-reading.json")),
            let readingData = try? JSONDecoder().decode(ReadingData.self, from: data),
            let verses = readingData.randomVerses,
            !verses.isEmpty
        else {
            return RandomVerseEntry(
                date: .now,
                pageNumber: 1,
                snippet: "Реве та стогне Дніпр широкий..."
            )
        }

        let dayNumber = Int(Date.now.timeIntervalSince1970 / 86_400)
        var index = dayNumber % verses.count
        if verses.count > 1 && index == (dayNumber - 1) % verses.count {
            index = (index + 1) % verses.count
        }
        let verse = verses[index]
        return RandomVerseEntry(date: .now, pageNumber: verse.pageNumber, snippet: verse.snippet)
    }

    private func nextRefreshDate() -> Date {
        let calendar = Calendar.current
        return calendar.date(
            byAdding: .day,
            value: 1,
            to: calendar.startOfDay(for: .now)
        ) ?? Date.now.addingTimeInterval(60 * 60 * 24)
    }
}

private struct RandomVerseWidgetView: View {
    @Environment(\.widgetFamily) private var family
    let entry: RandomVerseEntry

    private var isUkrainian: Bool {
        Locale.current.language.languageCode?.identifier == "uk"
    }

    private var maxLines: Int {
        switch family {
        case .systemSmall: 4
        case .systemLarge: 15
        default: 6
        }
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(isUkrainian ? "Випадковий вірш" : "Random Verse")
                .font(.headline)
                .foregroundStyle(Color(red: 61 / 255.0, green: 44 / 255.0, blue: 30 / 255.0))

            Divider()

            Text(entry.snippet)
                .font(.system(.body, design: .serif))
                .italic()
                .lineLimit(maxLines)

            Spacer(minLength: 0)

            Text(isUkrainian ? "Сторінка \(entry.pageNumber)" : "Page \(entry.pageNumber)")
                .font(.caption)
                .foregroundStyle(.secondary)
        }
        .padding()
        .containerBackground(for: .widget) {
            Color(red: 239 / 255.0, green: 233 / 255.0, blue: 223 / 255.0)
        }
        .widgetURL(URL(string: "malaknyzhka://book/\(entry.pageNumber)"))
    }
}

private struct RandomVerseWidget: Widget {
    let kind = "RandomVerseWidget"

    private var isUkrainian: Bool {
        Locale.current.language.languageCode?.identifier == "uk"
    }

    var body: some WidgetConfiguration {
        StaticConfiguration(kind: kind, provider: RandomVerseProvider()) { entry in
            RandomVerseWidgetView(entry: entry)
        }
        .configurationDisplayName(isUkrainian ? "Випадковий вірш" : "Random Verse")
        .description(
            isUkrainian
                ? "Щодня показує випадковий вірш із Малої Книжки."
                : "Shows a verse from Mala Knyzhka that changes daily."
        )
        .supportedFamilies([.systemSmall, .systemMedium, .systemLarge])
    }
}
