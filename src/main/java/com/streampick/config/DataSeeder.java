package com.streampick.config;

import static com.streampick.content.ContentType.MOVIE;
import static com.streampick.content.ContentType.SERIES;
import static com.streampick.content.Genre.*;

import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.streampick.content.Content;
import com.streampick.content.ContentRepository;
import com.streampick.content.ContentType;
import com.streampick.content.Genre;
import com.streampick.user.Role;
import com.streampick.user.User;
import com.streampick.user.UserRepository;

/** Fills an empty database with an admin account and a starter catalog so the API is usable right away. */
@Component
@ConditionalOnProperty(prefix = "app.seed", name = "enabled", havingValue = "true")
public class DataSeeder implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

	private final SeedProperties properties;

	private final UserRepository users;

	private final ContentRepository contents;

	private final PasswordEncoder passwordEncoder;

	public DataSeeder(SeedProperties properties, UserRepository users, ContentRepository contents,
			PasswordEncoder passwordEncoder) {
		this.properties = properties;
		this.users = users;
		this.contents = contents;
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		if (!users.existsByEmail(properties.adminEmail())) {
			users.save(new User(properties.adminEmail(), "Admin", passwordEncoder.encode(properties.adminPassword()),
					Role.ADMIN));
			log.info("Created admin account {}", properties.adminEmail());
		}
		if (contents.count() == 0) {
			List<Content> catalog = catalog();
			contents.saveAll(catalog);
			log.info("Seeded {} catalog titles", catalog.size());
		}
	}

	private static List<Content> catalog() {
		return List.of(
				item("Interstellar", "Explorers travel through a wormhole to find humanity a new home.", MOVIE, 2014, SCI_FI, DRAMA, ADVENTURE),
				item("Inception", "A thief who steals secrets through dreams takes one last job.", MOVIE, 2010, SCI_FI, ACTION, THRILLER),
				item("The Dark Knight", "Batman faces a criminal mastermind who wants to watch Gotham burn.", MOVIE, 2008, ACTION, CRIME, DRAMA),
				item("Arrival", "A linguist races to understand visitors before tensions boil over.", MOVIE, 2016, SCI_FI, DRAMA, MYSTERY),
				item("Dune", "A noble family is sent to rule the desert planet that holds the universe's most valuable resource.", MOVIE, 2021, SCI_FI, ADVENTURE),
				item("Parasite", "A poor family works its way into a wealthy household.", MOVIE, 2019, THRILLER, DRAMA, COMEDY),
				item("Spirited Away", "A girl must work in a spirit bathhouse to free her parents.", MOVIE, 2001, ANIMATION, FANTASY, ADVENTURE),
				item("Knives Out", "A detective untangles the death of a wealthy crime novelist.", MOVIE, 2019, MYSTERY, COMEDY, CRIME),
				item("Get Out", "A weekend visit to his girlfriend's family turns sinister.", MOVIE, 2017, HORROR, THRILLER, MYSTERY),
				item("La La Land", "A jazz pianist and an actress chase their dreams in Los Angeles.", MOVIE, 2016, ROMANCE, DRAMA, COMEDY),
				item("Mad Max: Fury Road", "A desert chase across a ruined world.", MOVIE, 2015, ACTION, ADVENTURE, SCI_FI),
				item("Coco", "A boy journeys into the Land of the Dead to learn his family's history.", MOVIE, 2017, ANIMATION, FANTASY, DRAMA),
				item("3 Idiots", "Two friends search for the classmate who changed how they saw engineering college.", MOVIE, 2009, COMEDY, DRAMA),
				item("Andhadhun", "A pianist pretending to be blind witnesses a murder.", MOVIE, 2018, THRILLER, CRIME, COMEDY),
				item("The Social Network", "The founding of Facebook and the lawsuits that followed.", MOVIE, 2010, DRAMA),
				item("My Octopus Teacher", "A filmmaker forms a bond with an octopus in a kelp forest.", MOVIE, 2020, DOCUMENTARY),
				item("Breaking Bad", "A chemistry teacher turns to making drugs to secure his family's future.", SERIES, 2008, CRIME, DRAMA, THRILLER),
				item("Stranger Things", "Kids in a small town uncover secret experiments and a hidden world.", SERIES, 2016, SCI_FI, HORROR, MYSTERY),
				item("Dark", "Four families in a German town are tied together across time.", SERIES, 2017, SCI_FI, MYSTERY, THRILLER),
				item("The Office", "Daily life at a paper company's regional branch, filmed as a documentary.", SERIES, 2005, COMEDY),
				item("Sherlock", "A modern take on the famous detective in London.", SERIES, 2010, CRIME, MYSTERY, DRAMA),
				item("Planet Earth II", "Wildlife in the planet's most remarkable habitats.", SERIES, 2016, DOCUMENTARY),
				item("Arcane", "Two sisters end up on opposite sides of a war between twin cities.", SERIES, 2021, ANIMATION, ACTION, FANTASY),
				item("Panchayat", "An engineering graduate takes a job as secretary of a remote village office.", SERIES, 2020, COMEDY, DRAMA),
				item("Sacred Games", "A Mumbai police officer receives a warning from a crime lord.", SERIES, 2018, CRIME, THRILLER, DRAMA));
	}

	private static Content item(String title, String description, ContentType type, int year, Genre... genres) {
		return new Content(title, description, type, year, Set.of(genres));
	}
}
