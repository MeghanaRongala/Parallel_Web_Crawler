package com.udacity.webcrawler;

import com.udacity.webcrawler.json.CrawlResult;
import com.udacity.webcrawler.parser.PageParser;
import com.udacity.webcrawler.parser.PageParserFactory;

import javax.inject.Inject;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.ForkJoinTask;
import java.util.concurrent.RecursiveTask;
import java.util.regex.Pattern;

/**
 * A concrete implementation of {@link WebCrawler} that runs multiple threads on a
 * {@link ForkJoinPool} to fetch and process multiple web pages in parallel.
 */
final class ParallelWebCrawler implements WebCrawler {

  private final Clock clock;
  private final Duration timeout;
  private final int popularWordCount;
  private final ForkJoinPool pool;
  private final List<Pattern> ignoredUrls;
  private final int maxDepth;
  private final PageParserFactory parserFactory;

  @Inject
  ParallelWebCrawler(
          Clock clock,
          @Timeout Duration timeout,
          @PopularWordCount int popularWordCount,
          @TargetParallelism int threadCount,
          @IgnoredUrls List<Pattern> ignoredUrls,
          @MaxDepth int maxDepth,
          PageParserFactory parserFactory) {
    this.clock = clock;
    this.timeout = timeout;
    this.popularWordCount = popularWordCount;
    this.pool = new ForkJoinPool(Math.min(threadCount,getMaxParallelism()));
    this.ignoredUrls = ignoredUrls;
    this.maxDepth = maxDepth;
    this.parserFactory = parserFactory;
  }

  @Override
  public CrawlResult crawl(List<String> startingUrls) {
    Set<String> urlsVisited = new ConcurrentSkipListSet<>();
    Map<String, Integer> wordCounts = new ConcurrentHashMap<>();


    try {
      List<ForkJoinTask<?>> tasks = new ArrayList<>();
      for (String url : startingUrls) {
        tasks.add(pool.submit(new CrawlTask(url, parserFactory, urlsVisited, wordCounts, 0, timeout,maxDepth ,ignoredUrls)));
      }

      for (ForkJoinTask<?> task : tasks) {
        task.join();
      }
    } finally {
      pool.shutdown(); // Crucial: Shut down the pool in the finally block
    }

    Map<String, Integer> sortedWordCounts = WordCounts.sort(wordCounts, popularWordCount);

    return new CrawlResult.Builder()
            .setWordCounts(sortedWordCounts)
            .setUrlsVisited(urlsVisited.size())
            .build();
  }

  @Override
  public int getMaxParallelism() {
    return Runtime.getRuntime().availableProcessors();
  }

  private static class CrawlTask extends RecursiveTask<Void> {
    private final String url;
    private final PageParserFactory parserFactory;
    private final Set<String> urlsVisited;
    private final Map<String, Integer> wordCounts;
    private final int depth;
    private final Duration timeout;
    private final int maxDepth;
    private final List<Pattern> ignoredUrls;

    public CrawlTask(String url, PageParserFactory parserFactory, Set<String> urlsVisited, Map<String, Integer> wordCounts, int depth, Duration timeout,int maxDepth ,List<Pattern> ignoredUrls) {
      this.url = url;
      this.parserFactory = parserFactory;
      this.urlsVisited = urlsVisited;
      this.wordCounts = wordCounts;
      this.depth = depth;
      this.timeout = timeout;
      this.maxDepth = maxDepth;
      this.ignoredUrls = ignoredUrls;
    }

    @Override
    protected Void compute() {

      if (depth >= maxDepth ) {
        return null;
      }
      for(Pattern pattern : ignoredUrls){
        if(pattern.matcher(url).matches()){
          return null;
        }
      }

      if (!urlsVisited.add(url)) {
        return null;
      }


      try {
        PageParser.Result result = parserFactory.get(url).parse();

        result.getWordCounts().forEach((word, count) ->
                wordCounts.merge(word, count, Integer::sum)
        );

        List<String> links = result.getLinks();
        List<CrawlTask> subtasks = new ArrayList<>();
        for (String link : links) {
          subtasks.add(new CrawlTask(link, parserFactory, urlsVisited, wordCounts, depth + 1, timeout,maxDepth,ignoredUrls));
        }

        invokeAll(subtasks);
      } catch (Exception e) {
        System.err.println("Error parsing URL: " + url + ": " + e.getMessage());
      }

      return null;
    }
  }
}