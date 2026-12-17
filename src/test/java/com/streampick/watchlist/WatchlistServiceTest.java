package com.streampick.watchlist;

import static com.streampick.content.ContentFixtures.content;
import static com.streampick.content.Genre.DRAMA;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.streampick.common.ConflictException;
import com.streampick.common.NotFoundException;
import com.streampick.content.ContentRepository;
import com.streampick.user.UserRepository;

@ExtendWith(MockitoExtension.class)
class WatchlistServiceTest {

	@Mock
	private WatchlistRepository watchlist;

	@Mock
	private ContentRepository contents;

	@Mock
	private UserRepository users;

	@InjectMocks
	private WatchlistService service;

	@Test
	void addsATitle() {
		when(contents.findById(5L)).thenReturn(Optional.of(content(5, "Film", 0, 0, DRAMA)));
		when(watchlist.existsByUserIdAndContentId(1L, 5L)).thenReturn(false);
		when(watchlist.save(any(WatchlistItem.class))).thenAnswer(inv -> inv.getArgument(0));

		assertThat(service.add(1L, 5L).content().title()).isEqualTo("Film");
	}

	@Test
	void rejectsDuplicates() {
		when(contents.findById(5L)).thenReturn(Optional.of(content(5, "Film", 0, 0, DRAMA)));
		when(watchlist.existsByUserIdAndContentId(1L, 5L)).thenReturn(true);

		assertThatThrownBy(() -> service.add(1L, 5L)).isInstanceOf(ConflictException.class);
		verify(watchlist, never()).save(any());
	}

	@Test
	void rejectsUnknownContent() {
		when(contents.findById(5L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.add(1L, 5L)).isInstanceOf(NotFoundException.class);
	}

	@Test
	void removingSomethingNotSavedFails() {
		when(watchlist.findByUserIdAndContentId(1L, 5L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.remove(1L, 5L)).isInstanceOf(NotFoundException.class);
	}
}
