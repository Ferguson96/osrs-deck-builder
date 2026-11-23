package com.osrsdeckbuilder.game;

/** A card instance in a deck or pile. */
public final class Card
{
	public int uid;
	public String id;
	public boolean up;
	public boolean perm;

	public Card() { }

	public Card(int uid, String id, boolean up)
	{
		this.uid = uid;
		this.id = id;
		this.up = up;
	}

	public Defs.CardDef def() { return Defs.CARDS.get(id); }
}
