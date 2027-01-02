package com.grahambartley.hardwired.power;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.hardwired.config.BurnRates;
import com.grahambartley.hardwired.config.PowerRatings;
import com.grahambartley.hardwired.config.PowerSettings;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SourceKindTest {

  private static final PowerRatings RATINGS = new PowerRatings(11, 12, 13, 14);
  private static final BurnRates BURN = new BurnRates(7, 5, 3);

  @ParameterizedTest(name = "{0} is rated {1}, burns fuel {2} at {3}")
  @CsvSource({"CELL,11,true,7", "GENERATOR,12,true,5", "SOLAR,13,false,0", "DYNAMO,14,false,0"})
  void eachSourceReadsItsOwnRatingAndBurn(SourceKind kind, int rating, boolean fuel, int burn) {
    PowerSettings settings = mock(PowerSettings.class);
    when(settings.ratings()).thenReturn(RATINGS);
    assertEquals(rating, kind.rating(settings));
    assertEquals(fuel, kind.burnsFuel());
    assertEquals(burn, kind.chargePerLoadMinute(BURN));
  }
}
