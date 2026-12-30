package com.banamex.app.client;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;

class FulfillmentMappingRefreshJobTest {

  @Test
  void elJobDiarioRefrescaLaCache() {
    // Given
    FulfillmentMappingCache cache = mock(FulfillmentMappingCache.class);
    FulfillmentMappingRefreshJob job = new FulfillmentMappingRefreshJob(cache);

    // When
    job.refresh();

    // Then
    verify(cache).refresh();
  }
}
