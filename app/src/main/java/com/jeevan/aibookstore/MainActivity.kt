package com.jeevan.aibookstore

import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val listView = findViewById<ListView>(R.id.storyList)

        val stories = arrayOf(
            "Love in College",
            "Haunted Midnight House",
            "Journey to Mars",
            "The Secret Billionaire",
            "Motivation for Success",
            "The Lost Kingdom",
            "AI World Future",
            "Heart of a Stranger"
        )

        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, stories)

        listView.adapter = adapter

    }
}